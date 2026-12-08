package br.com.asa.app_teste.ui.home

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import br.com.asa.app_teste.R
import br.com.asa.app_teste.ui.sale.SaleActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<Button>(R.id.sellButton).setOnClickListener {
            startActivity(Intent(this, SaleActivity::class.java))
        }
    }
}