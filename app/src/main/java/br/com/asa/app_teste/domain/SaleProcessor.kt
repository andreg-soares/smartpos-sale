package br.com.asa.app_teste.domain

import android.util.Log
import br.com.asa.network.PaymentAPI
import br.com.asa.network.model.TransactionRequest
import br.com.asa.network.model.TransactionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class SaleProcessor(
    private val api: PaymentAPI,
    private val printer: Printer,
    private val merchantId: String,
    private val terminalId: String,
    private val timeoutMs: Long = 15_000,
    private val pollIntervalMs: Long = 1_000
) {
    suspend fun process(sale: Sale): Sale {
        val request = TransactionRequest(
            sale.paymentType,
            sale.transactionId,
            sale.amount,
            merchantId,
            terminalId
        )

        val finalStatus: TransactionStatus? = try {
            withTimeoutOrNull(timeoutMs) { authorizeAndPoll(request) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("SaleProcessor", "authorize/poll failed", e)
            null
        }
        val status = if (finalStatus != null) finalStatus.toSaleStatus() else undo(request)
        return sale.copy(status = status).also {
            try {
                printer.print(it)
            } catch (e: Exception) {
                Log.w("SaleProcessor", "printer.print failed", e)
            }
        }
    }

    private suspend fun authorizeAndPoll(request: TransactionRequest): TransactionStatus {
        api.authorize(request)
        while (true) {
            api.poll(request.transactionId)?.let { return it.status }
            delay(pollIntervalMs)
        }
    }

    private suspend fun undo(request: TransactionRequest): SaleStatus =
        withContext(NonCancellable) {
            repeat(3) { attempt ->
                try {
                    api.undo(request)
                    return@withContext SaleStatus.UNDONE
                } catch (e: Exception) {
                    if (attempt < 2) delay(500)
                }
            }
            SaleStatus.UNDO_FAILED
        }

    fun TransactionStatus.toSaleStatus() = when (this) {
        TransactionStatus.APPROVED -> SaleStatus.APPROVED
        TransactionStatus.REJECTED -> SaleStatus.REJECTED
        TransactionStatus.UNDONE -> SaleStatus.UNDONE
    }

}