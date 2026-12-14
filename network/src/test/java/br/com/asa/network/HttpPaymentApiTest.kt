package br.com.asa.network

import br.com.asa.network.http.HttpPaymentApi
import org.junit.Assert
import org.junit.Test

class HttpPaymentApiTest {
    private val key = ByteArray(32)

    @Test
    fun plainHttp() {
        Assert.assertThrows(IllegalArgumentException::class.java) {
            HttpPaymentApi(
                "http://api.example.com",
                key
            )
        }
    }

    @Test
    fun httpsAccepted() {
        HttpPaymentApi("https://api.example.com", key)
    }
}