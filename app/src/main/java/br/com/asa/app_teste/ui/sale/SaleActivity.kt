package br.com.asa.app_teste.ui.sale

import android.os.Bundle
import android.text.method.DigitsKeyListener
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioGroup
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import br.com.asa.app_teste.App
import br.com.asa.app_teste.R
import br.com.asa.app_teste.domain.Sale
import br.com.asa.app_teste.domain.SaleStatus
import br.com.asa.app_teste.domain.label
import br.com.asa.app_teste.domain.toReais
import br.com.asa.app_teste.print.ReceiptRenderer
import br.com.asa.app_teste.ui.sale.adapter.SaleAdapter
import br.com.asa.network.model.PaymentType
import kotlinx.coroutines.launch

class SaleActivity : AppCompatActivity() {

    private val viewModel: SaleViewModel by viewModels {
        SaleViewModel.Factory((application as App).saleProcessor)
    }
    private val adapter = SaleAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sale)

        val amount = findViewById<EditText>(R.id.amountInput)

        amount.keyListener = DigitsKeyListener.getInstance("0123456789R$ ,.")
        amount.addTextChangedListener(MoneyMask())
        amount.setText("0")

        val paymentGroup = findViewById<RadioGroup>(R.id.paymentGroup)
        val payButton = findViewById<Button>(R.id.payButton)
        val loadingOverlay = findViewById<View>(R.id.loadingOverlay)
        findViewById<RecyclerView>(R.id.salesList).apply {
            layoutManager = LinearLayoutManager(this@SaleActivity)
            adapter = this@SaleActivity.adapter
        }

        payButton.setOnClickListener {
            val type =
                if (paymentGroup.checkedRadioButtonId == R.id.radioCredit) PaymentType.CREDIT else PaymentType.DEBIT
            viewModel.startSale(amount.text.toString(), type)
            amount.setText("0")
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { state ->
                        amount.error = state.amountError?.let { getString(it) }
                        adapter.submitList(state.sales)
                        loadingOverlay.isVisible = state.sales.any { it.status == SaleStatus.PROCESSING }
                    }
                }
                launch { viewModel.finished.collect { showReceipt(it) } }
            }
        }
    }

    private fun showReceipt(sale: Sale) {
        val image = ImageView(this).apply {
            setImageBitmap(ReceiptRenderer.render(this@SaleActivity, sale))
            adjustViewBounds = true
            setPadding(24, 24, 24, 24)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.sale_finished_title)
            .setView(image)
            .setPositiveButton(R.string.action_close, null)
            .show()
    }
}