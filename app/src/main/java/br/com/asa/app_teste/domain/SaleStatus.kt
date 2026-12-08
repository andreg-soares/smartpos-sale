package br.com.asa.app_teste.domain

enum class SaleStatus { PROCESSING, APPROVED, REJECTED, UNDONE, UNDO_FAILED }

fun SaleStatus.label() = when (this) {
    SaleStatus.PROCESSING -> "PROCESSANDO"
    SaleStatus.APPROVED -> "APROVADA"
    SaleStatus.REJECTED -> "REJEITADA"
    SaleStatus.UNDONE -> "DESFEITA"
    SaleStatus.UNDO_FAILED -> "FALHA AO DESFAZER"
}