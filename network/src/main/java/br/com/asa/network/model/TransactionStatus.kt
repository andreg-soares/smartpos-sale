package br.com.asa.network.model


enum class TransactionStatus(val data: String)  {
    APPROVED("APROVADA"),
    REJECTED("REJEITADA"),
    UNDONE("DESFEITA");

    companion object {
        fun fromData(value: String): TransactionStatus =
            entries.firstOrNull{ it.data == value } ?: throw IllegalArgumentException("Error status value")
    }

}