package br.com.asa.app_teste.ui.sale.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import br.com.asa.app_teste.domain.Sale
import br.com.asa.app_teste.domain.SaleStatus
import br.com.asa.app_teste.domain.label
import br.com.asa.app_teste.domain.toReais
import br.com.asa.network.model.PaymentType
import br.com.asa.network.model.label

class SaleAdapter : ListAdapter<Sale, SaleAdapter.VH>(Diff) {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(android.R.id.text1)
        val subtitle: TextView = view.findViewById(android.R.id.text2)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(
            LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
        )

    override fun onBindViewHolder(holder: VH, position: Int) {
        val sale = getItem(position)
        holder.title.text = "${sale.amount.toReais()} · ${sale.paymentType.label()}"
        holder.subtitle.text = "${sale.status.label()} · ${sale.transactionId.take(8)}"
    }

    private object Diff : DiffUtil.ItemCallback<Sale>() {
        override fun areItemsTheSame(a: Sale, b: Sale) = a.transactionId == b.transactionId
        override fun areContentsTheSame(a: Sale, b: Sale) = a == b
    }
}