package br.com.asa.app_teste.print

import android.content.Context
import br.com.asa.app_teste.domain.Printer
import br.com.asa.app_teste.domain.Sale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class ReceiptPrinter(private val context: Context) : Printer {

    private val mutex = Mutex()

    override suspend fun print(sale: Sale) = mutex.withLock {
        val bitmap = withContext(Dispatchers.Main) { ReceiptRenderer.render(context, sale) }
        check(bitmap.width > 0 && bitmap.height > 0) { "empty receipt" }
    }
}