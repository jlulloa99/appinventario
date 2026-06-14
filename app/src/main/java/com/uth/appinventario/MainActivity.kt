package com.uth.appinventario

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var etIdProducto: EditText
    private lateinit var etNombre: EditText
    private lateinit var etPrecio: EditText
    private lateinit var etStock: EditText
    private lateinit var etBarcode: EditText
    private lateinit var etStockMinimo: EditText

    private lateinit var btnAgregar: Button
    private lateinit var btnActualizar: Button
    private lateinit var btnEliminar: Button
    private lateinit var btnMovimientos: Button
    private lateinit var btnResumen: Button

    private lateinit var listProductos: ListView
    private lateinit var dbHelper: DBHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etIdProducto = findViewById(R.id.etIdProducto)
        etNombre = findViewById(R.id.etNombre)
        etPrecio = findViewById(R.id.etPrecio)
        etStock = findViewById(R.id.etStock)
        etBarcode = findViewById(R.id.etBarcode)
        etStockMinimo = findViewById(R.id.etStockMinimo)

        btnAgregar = findViewById(R.id.btnAgregar)
        btnActualizar = findViewById(R.id.btnActualizar)
        btnEliminar = findViewById(R.id.btnEliminar)
        btnMovimientos = findViewById(R.id.btnMovimientos)
        btnResumen = findViewById(R.id.btnResumen)

        listProductos = findViewById(R.id.listProductos)
        dbHelper = DBHelper(this)

        cargarProductos()

        btnAgregar.setOnClickListener {
            agregarProducto()
        }

        btnActualizar.setOnClickListener {
            actualizarProducto()
        }

        btnEliminar.setOnClickListener {
            eliminarProducto()
        }

        btnMovimientos.setOnClickListener {
            val intent = Intent(this, MovimientosActivity::class.java)
            startActivity(intent)
        }

        btnResumen.setOnClickListener {
            val intent = Intent(this, ResumenActivity::class.java)
            startActivity(intent)
        }

        listProductos.setOnItemClickListener { _, _, position, _ ->
            val item = listProductos.adapter.getItem(position).toString()
            val id = obtenerIdDesdeTexto(item)

            if (id != null) {
                etIdProducto.setText(id.toString())
                Toast.makeText(this, "Producto seleccionado ID: $id", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        cargarProductos()
    }

    private fun agregarProducto() {
        val nombre = etNombre.text.toString()
        val precioTexto = etPrecio.text.toString()
        val stockTexto = etStock.text.toString()
        val barcode = etBarcode.text.toString()
        val stockMinimoTexto = etStockMinimo.text.toString()

        if (nombre.isEmpty() || precioTexto.isEmpty() || stockTexto.isEmpty() || stockMinimoTexto.isEmpty()) {
            Toast.makeText(this, "Complete los campos obligatorios", Toast.LENGTH_SHORT).show()
            return
        }

        val precio = precioTexto.toDouble()
        val stock = stockTexto.toInt()
        val stockMinimo = stockMinimoTexto.toInt()

        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())

        val resultado = dbHelper.agregarProducto(
            nombre,
            precio,
            stock,
            barcode,
            stockMinimo,
            fecha
        )

        if (resultado) {
            Toast.makeText(this, "Producto agregado correctamente", Toast.LENGTH_SHORT).show()
            limpiarCampos()
            cargarProductos()
        } else {
            Toast.makeText(this, "No se pudo agregar el producto", Toast.LENGTH_SHORT).show()
        }
    }

    private fun actualizarProducto() {
        val idTexto = etIdProducto.text.toString()
        val nombre = etNombre.text.toString()
        val precioTexto = etPrecio.text.toString()
        val stockTexto = etStock.text.toString()
        val barcode = etBarcode.text.toString()
        val stockMinimoTexto = etStockMinimo.text.toString()

        if (
            idTexto.isEmpty() ||
            nombre.isEmpty() ||
            precioTexto.isEmpty() ||
            stockTexto.isEmpty() ||
            stockMinimoTexto.isEmpty()
        ) {
            Toast.makeText(this, "Complete todos los campos para actualizar", Toast.LENGTH_SHORT).show()
            return
        }

        val id = idTexto.toInt()
        val precio = precioTexto.toDouble()
        val stock = stockTexto.toInt()
        val stockMinimo = stockMinimoTexto.toInt()

        val resultado = dbHelper.actualizarProducto(
            id,
            nombre,
            precio,
            stock,
            barcode,
            stockMinimo
        )

        if (resultado) {
            Toast.makeText(this, "Producto actualizado correctamente", Toast.LENGTH_SHORT).show()
            limpiarCampos()
            cargarProductos()
        } else {
            Toast.makeText(this, "No se encontró el producto", Toast.LENGTH_SHORT).show()
        }
    }

    private fun eliminarProducto() {
        val idTexto = etIdProducto.text.toString()

        if (idTexto.isEmpty()) {
            Toast.makeText(this, "Ingrese el ID del producto", Toast.LENGTH_SHORT).show()
            return
        }

        val id = idTexto.toInt()

        val resultado = dbHelper.eliminarProducto(id)

        if (resultado) {
            Toast.makeText(this, "Producto eliminado correctamente", Toast.LENGTH_SHORT).show()
            limpiarCampos()
            cargarProductos()
        } else {
            Toast.makeText(this, "No se encontró el producto", Toast.LENGTH_SHORT).show()
        }
    }

    private fun cargarProductos() {
        val lista = dbHelper.obtenerProductos()

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            lista
        )

        listProductos.adapter = adapter
    }

    private fun limpiarCampos() {
        etIdProducto.text.clear()
        etNombre.text.clear()
        etPrecio.text.clear()
        etStock.text.clear()
        etBarcode.text.clear()
        etStockMinimo.text.clear()
    }

    private fun obtenerIdDesdeTexto(texto: String): Int? {
        return try {
            val primeraLinea = texto.lines().first()
            primeraLinea.replace("ID: ", "").trim().toInt()
        } catch (e: Exception) {
            null
        }
    }
}