package br.com.asa.network.http

import android.util.Base64
import br.com.asa.network.PaymentAPI
import br.com.asa.network.crypto.AesGcm
import br.com.asa.network.model.PollingResponse
import br.com.asa.network.model.TransactionRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

class HttpPaymentApi(
    private val baseUrl: String,
    private val aesKey: ByteArray
) : PaymentAPI {

    init {
        require(baseUrl.startsWith("https://")) { "baseUrl must use HTTPS" }
    }

    override suspend fun authorize(request: TransactionRequest) {
        post("/authorization", request)
    }

    override suspend fun undo(request: TransactionRequest) {
        post("/undo", request)
    }

    override suspend fun poll(transactionId: String): PollingResponse? =
        withContext(Dispatchers.IO) {
            val id = URLEncoder.encode(transactionId, "UTF-8")
            val conn = open("/polling?transactionId=$id")
            try {
                conn.requestMethod = "GET"
                when (val code = conn.responseCode) {
                    200, 201 -> PollingResponse.fromJson(
                        conn.getInputStream().bufferedReader().use { it.readText() })

                    204, 404 -> null
                    else -> throw IOException("failed: HTTP $code")
                }
            } finally {
                conn.disconnect()
            }
        }

    private suspend fun post(url: String, request: TransactionRequest) =
        withContext(Dispatchers.IO) {
            val conn = open(url)
            try {
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "text/plain; charset=utf-8")
                val body = Base64.encode(
                    AesGcm.encrypt(request.toJson().toByteArray(Charsets.UTF_8), aesKey),
                    Base64.NO_WRAP
                )
                conn.outputStream.use { it.write(body) }
                val code = conn.responseCode
                if (code != 200 && code != 201) throw IOException("response code $code")
            } finally {
                conn.disconnect()
            }
        }

    private fun open(url: String): HttpsURLConnection =
        (URL(baseUrl + url).openConnection() as HttpsURLConnection).apply {
            connectTimeout = 5_000
            readTimeout = 5_000
        }
}