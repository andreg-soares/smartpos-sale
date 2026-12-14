package br.com.asa.network

import br.com.asa.network.model.PaymentType
import br.com.asa.network.model.TransactionRequest
import org.json.JSONObject
import org.junit.Assert
import org.junit.Test

class TransactionRequestTest {

    private fun request(
        amount: Long = 1000,
        merchantId: String = "123456789012345",
        terminalId: String = "12345678",
        transactionId: String = "x-1"
    ) = TransactionRequest(PaymentType.CREDIT, transactionId, amount, merchantId, terminalId)

    @Test
    fun followsTheApiContract() {
        val json = JSONObject(request().toJson())

        Assert.assertEquals("Credito", json.getString("paymentType"))
        Assert.assertEquals("x-1", json.getString("transactionId"))
        Assert.assertEquals(1000L, json.getLong("amount"))
        Assert.assertEquals("123456789012345", json.getString("merchantId"))
        Assert.assertEquals("12345678", json.getString("terminalId"))
    }

    @Test
    fun merchantId() {
        Assert.assertThrows(IllegalArgumentException::class.java) { request(merchantId = "12345678901234") }
        Assert.assertThrows(IllegalArgumentException::class.java) { request(merchantId = "1234567890123456") }
        Assert.assertThrows(IllegalArgumentException::class.java) { request(merchantId = "12345678901234a") }
    }

    @Test
    fun terminalId() {
        Assert.assertThrows(IllegalArgumentException::class.java) { request(terminalId = "1234567") }
    }

    @Test
    fun amount() {
        Assert.assertThrows(IllegalArgumentException::class.java) { request(amount = 0) }
    }

    @Test
    fun transactionId() {
        Assert.assertThrows(IllegalArgumentException::class.java) { request(transactionId = " ") }
    }
}