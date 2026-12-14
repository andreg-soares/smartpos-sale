package br.com.asa.app_teste.ui.sale

import android.os.Bundle
import android.text.method.DigitsKeyListener
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.ScrollView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.view.setPadding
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
        SaleViewModel.Factory((application as App).saleRepository)
    }
    private val adapter = SaleAdapter()
    private var resultDialog: AlertDialog? = null
    private var resultDialogFor: String? = null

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
                viewModel.state.collect { state ->
                    amount.error = state.amountError?.let { getString(it) }
                    adapter.submitList(state.sales)

                    val processing = state.sales.any { it.status == SaleStatus.PROCESSING }
                    loadingOverlay.isVisible = processing
                    keepScreenOn(processing)

                    state.resultToShow?.let { if (it.transactionId != resultDialogFor) showResult(it) }
                }
            }
        }
    }

    private fun keepScreenOn(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun showResult(sale: Sale) {
        resultDialogFor = sale.transactionId

        val image = ImageView(this).apply {
            setImageBitmap(ReceiptRenderer.render(this@SaleActivity, sale))
            adjustViewBounds = true
            setPadding(24, 24, 24, 24)
        }

        val builder = AlertDialog.Builder(this)
            .setTitle(R.string.sale_finished_title)
            .setView(ScrollView(this).apply { addView(image) })
            .setPositiveButton(R.string.action_close, null)
            .setOnDismissListener { viewModel.resultShow(sale.transactionId) }
        if (!sale.printed) {
            builder.setNeutralButton(R.string.action_reprint) { _, _ -> viewModel.reprint(sale.transactionId) }
        }
        resultDialog = builder.show()
    }

    override fun onDestroy() {
        resultDialog?.setOnDismissListener(null)
        resultDialog?.dismiss()
        resultDialog = null
        resultDialogFor = null
        super.onDestroy()
    }
}