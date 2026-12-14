package br.com.asa.app_teste.domain

interface Printer {
    suspend fun print(sale: Sale)
}