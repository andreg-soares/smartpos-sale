package br.com.asa.app_teste.ui.sale

import androidx.annotation.StringRes
import br.com.asa.app_teste.domain.Sale

data class SaleUiState(
    val sales: List<Sale> = emptyList(),
    @StringRes val amountError: Int? = null,
    val resultToShow: Sale? = null,
)
