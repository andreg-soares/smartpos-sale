package br.com.asa.network

import br.com.asa.network.model.PaymentType
import br.com.asa.network.model.PollingResponse
import br.com.asa.network.model.TransactionStatus
import org.junit.Assert
import org.junit.Test

class PollingResponseTest {

    private fun json(status: String, paymentType: String = "Debito") = """
        {
          "paymentType": "$paymentType",
          "transactionId": "x-1",
          "amount": 1050,
          "merchantId": "123456789012345",
          "terminalId": "12345678",
          "status": "$status"
        }
    """.trimIndent()

    @Test
    fun everyStatusOfTheContract() {
        Assert.assertEquals(
            TransactionStatus.APPROVED,
            PollingResponse.fromJson(json("APROVADA")).status
        )
        Assert.assertEquals(
            TransactionStatus.REJECTED,
            PollingResponse.fromJson(json("REJEITADA")).status
        )
        Assert.assertEquals(
            TransactionStatus.UNDONE,
            PollingResponse.fromJson(json("DESFEITA")).status
        )
    }

    @Test
    fun areReadFromTheJson() {
        val response = PollingResponse.fromJson(json("APROVADA", paymentType = "Credito"))

        Assert.assertEquals(PaymentType.CREDIT, response.paymentType)
        Assert.assertEquals("x-1", response.transactionId)
        Assert.assertEquals(1050L, response.amount)
    }

    @Test
    fun unknownStatusError() {
        Assert.assertThrows(IllegalArgumentException::class.java) { PollingResponse.fromJson(json("PENDENTE")) }
    }
}