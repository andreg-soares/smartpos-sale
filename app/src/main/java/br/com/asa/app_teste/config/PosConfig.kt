package br.com.asa.app_teste.config

object PosConfig {
    const val MERCHANT_ID = "123456789012345"
    const val TERMINAL_ID = "12345678"
    const val BASE_URL = "https://api.teste.com"
    const val USE_MOCK = true

    val AES_KEY: ByteArray = ByteArray(32) { it.toByte() }
}