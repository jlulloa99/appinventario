package com.uth.appinventario

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class ResumenActivity : AppCompatActivity() {

    private lateinit var tvValorTotal: TextView
    private lateinit var listTopProductos: ListView
    private lateinit var listAlertas: ListView
    private lateinit var btnVolverResumen: Button

    private lateinit var dbHelper: DBHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_resumen)

        tvValorTotal = findViewById(R.id.tvValorTotal)
        listTopProductos = findViewById(R.id.listTopProductos)
        listAlertas = findViewById(R.id.listAlertas)
        btnVolverResumen = findViewById(R.id.btnVolverResumen)

        dbHelper = DBHelper(this)

        cargarResumen()

        btnVolverResumen.setOnClickListener {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        cargarResumen()
    }

    private fun cargarResumen() {
        val valorTotal = dbHelper.calcularValorTotalInventario()

        tvValorTotal.text = "Valor total del inventario: L. %.2f".format(valorTotal)

        val topProductos = dbHelper.obtenerTop5Productos()

        val adapterTop = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            topProductos
        )

        listTopProductos.adapter = adapterTop

        val alertas = dbHelper.obtenerAlertasActivas()

        val adapterAlertas = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            alertas
        )

        listAlertas.adapter = adapterAlertas
    }
}