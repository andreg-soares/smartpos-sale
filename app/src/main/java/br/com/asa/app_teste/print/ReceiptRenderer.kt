package br.com.asa.app_teste.print

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Bitmap.Config.ARGB_8888
import android.graphics.Canvas
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import br.com.asa.app_teste.R
import br.com.asa.app_teste.config.PosConfig
import br.com.asa.app_teste.domain.Sale
import br.com.asa.app_teste.domain.label
import br.com.asa.app_teste.domain.toReais
import br.com.asa.network.model.label
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReceiptRenderer {

    fun render(context: Context, sale: Sale, widthPx: Int = 384): Bitmap {
        val view = LayoutInflater.from(context).inflate(R.layout.receipt, null)
        view.findViewById<TextView>(R.id.receiptTransactionId).text = sale.transactionId
        view.findViewById<TextView>(R.id.receiptPaymentType).text = sale.paymentType.label()
        view.findViewById<TextView>(R.id.receiptAmount).text = sale.amount.toReais()
        view.findViewById<TextView>(R.id.receiptStatus).text = sale.status.label()

        view.findViewById<TextView>(R.id.receiptDate).text =
            SimpleDateFormat(
                "dd/MM/yyyy HH:mm:ss",
                Locale.forLanguageTag("pt-BR")
            ).format(Date(sale.createdAt))
        view.findViewById<TextView>(R.id.receiptMerchantId).text = PosConfig.MERCHANT_ID
        view.findViewById<TextView>(R.id.receiptTerminalId).text = PosConfig.TERMINAL_ID

        view.measure(
            View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)

        val bitmap = Bitmap.createBitmap(view.measuredWidth, view.measuredHeight, ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        view.draw(canvas)
        return bitmap
    }
}