package com.uth.appinventario

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MovimientosActivity : AppCompatActivity() {

    private lateinit var etProductoIdMovimiento: EditText
    private lateinit var etCantidadMovimiento: EditText
    private lateinit var etNotasMovimiento: EditText
    private lateinit var spTipoMovimiento: Spinner
    private lateinit var btnGuardarMovimiento: Button
    private lateinit var btnVolverProductos: Button
    private lateinit var listMovimientos: ListView

    private lateinit var dbHelper: DBHelper

    private val tiposMovimiento = arrayOf("ENTRADA", "SALIDA")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_movimientos)

        etProductoIdMovimiento = findViewById(R.id.etProductoIdMovimiento)
        etCantidadMovimiento = findViewById(R.id.etCantidadMovimiento)
        etNotasMovimiento = findViewById(R.id.etNotasMovimiento)
        spTipoMovimiento = findViewById(R.id.spTipoMovimiento)
        btnGuardarMovimiento = findViewById(R.id.btnGuardarMovimiento)
        btnVolverProductos = findViewById(R.id.btnVolverProductos)
        listMovimientos = findViewById(R.id.listMovimientos)

        dbHelper = DBHelper(this)

        val adapterTipos = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            tiposMovimiento
        )
        adapterTipos.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spTipoMovimiento.adapter = adapterTipos

        cargarMovimientos()

        btnGuardarMovimiento.setOnClickListener {
            guardarMovimiento()
        }

        btnVolverProductos.setOnClickListener {
            finish()
        }
    }

    private fun guardarMovimiento() {
        val productoIdTexto = etProductoIdMovimiento.text.toString()
        val cantidadTexto = etCantidadMovimiento.text.toString()
        val notas = etNotasMovimiento.text.toString()
        val tipo = spTipoMovimiento.selectedItem.toString()

        if (productoIdTexto.isEmpty() || cantidadTexto.isEmpty()) {
            Toast.makeText(this, "Ingrese ID del producto y cantidad", Toast.LENGTH_SHORT).show()
            return
        }

        val productoId = productoIdTexto.toInt()
        val cantidad = cantidadTexto.toInt()

        if (cantidad <= 0) {
            Toast.makeText(this, "La cantidad debe ser mayor a 0", Toast.LENGTH_SHORT).show()
            return
        }

        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())

        val mensaje = dbHelper.registrarMovimiento(
            productoId,
            cantidad,
            tipo,
            fecha,
            notas
        )

        Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show()

        if (mensaje == "Movimiento registrado correctamente") {
            limpiarCampos()
            cargarMovimientos()
        }
    }

    private fun cargarMovimientos() {
        val lista = dbHelper.obtenerMovimientos()

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            lista
        )

        listMovimientos.adapter = adapter
    }

    private fun limpiarCampos() {
        etProductoIdMovimiento.text.clear()
        etCantidadMovimiento.text.clear()
        etNotasMovimiento.text.clear()
    }
}