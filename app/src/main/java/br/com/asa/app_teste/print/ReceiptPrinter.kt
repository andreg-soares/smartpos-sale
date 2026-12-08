package br.com.asa.app_teste.print

import android.content.Context
import br.com.asa.app_teste.domain.Printer
import br.com.asa.app_teste.domain.Sale

class ReceiptPrinter(private val context: Context) : Printer {

    override fun print(sale: Sale) {
        ReceiptRenderer.render(context, sale)
    }
}