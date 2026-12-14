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
            undo(request)
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "authorize/poll failed", e)
            null
        }

        val status = finalStatus?.toSaleStatus() ?: undo(request)
        val result = sale.copy(status = status)
        return result.copy(printed = print(result))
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
            repeat(UNDO_ATTEMPTS) { attempt ->
                try {
                    api.undo(request)
                    return@withContext SaleStatus.UNDONE
                } catch (e: Exception) {
                    Log.w(TAG, "Undo attempt ${attempt + 1} failed", e)
                    if (attempt < UNDO_ATTEMPTS - 1) delay(UNDO_RETRY_DELAY_MS)
                }
            }
            SaleStatus.UNDO_FAILED
        }

    suspend fun print(sale: Sale): Boolean = try {
        printer.print(sale)
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "printer.print error", e)
        false
    }

    private fun TransactionStatus.toSaleStatus() = when (this) {
        TransactionStatus.APPROVED -> SaleStatus.APPROVED
        TransactionStatus.REJECTED -> SaleStatus.REJECTED
        TransactionStatus.UNDONE -> SaleStatus.UNDONE
    }

    private companion object {
        const val TAG = "SaleProcessor"
        const val UNDO_ATTEMPTS = 3
        const val UNDO_RETRY_DELAY_MS = 500L
    }
}