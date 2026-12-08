package br.com.asa.app_teste.ui.sale

import android.text.Editable
import android.text.Selection
import android.text.TextWatcher
import br.com.asa.app_teste.domain.toReais

class MoneyMask : TextWatcher {
    private var editing = false

    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

    override fun afterTextChanged(s: Editable?) {
        if (editing || s == null) return
        editing = true
        val cents = s.toString().filter(Char::isDigit).take(12).toLongOrNull() ?: 0L
        s.replace(0, s.length, cents.toReais())
        Selection.setSelection(s, s.length)
        editing = false
    }
}