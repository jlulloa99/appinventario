package com.uth.appinventario

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBHelper(context: Context) : SQLiteOpenHelper(context, "inventario.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE products (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                price REAL NOT NULL,
                stock INTEGER NOT NULL,
                barcode TEXT,
                min_stock INTEGER DEFAULT 0,
                created_at TEXT
            )
        """)

        db.execSQL("""
            CREATE TABLE movements (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                product_id INTEGER NOT NULL,
                qty INTEGER NOT NULL,
                type TEXT NOT NULL,
                date TEXT NOT NULL,
                notes TEXT,
                FOREIGN KEY(product_id) REFERENCES products(id)
            )
        """)

        db.execSQL("""
            CREATE TABLE alerts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                product_id INTEGER NOT NULL,
                alert_type TEXT NOT NULL,
                message TEXT NOT NULL,
                date TEXT NOT NULL,
                status TEXT NOT NULL,
                FOREIGN KEY(product_id) REFERENCES products(id)
            )
        """)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS alerts")
        db.execSQL("DROP TABLE IF EXISTS movements")
        db.execSQL("DROP TABLE IF EXISTS products")
        onCreate(db)
    }

    fun agregarProducto(
        name: String,
        price: Double,
        stock: Int,
        barcode: String,
        minStock: Int,
        createdAt: String
    ): Boolean {
        val db = writableDatabase
        val values = ContentValues()

        val codigoFinal = if (barcode.isEmpty()) {
            "INT-${System.currentTimeMillis()}"
        } else {
            barcode
        }

        values.put("name", name)
        values.put("price", price)
        values.put("stock", stock)
        values.put("barcode", codigoFinal)
        values.put("min_stock", minStock)
        values.put("created_at", createdAt)

        val resultado = db.insert("products", null, values)

        return resultado != -1L
    }

    fun obtenerProductos(): ArrayList<String> {
        val lista = ArrayList<String>()
        val db = readableDatabase

        val cursor = db.rawQuery(
            "SELECT id, name, price, stock, barcode, min_stock FROM products ORDER BY id DESC",
            null
        )

        while (cursor.moveToNext()) {
            val id = cursor.getInt(0)
            val name = cursor.getString(1)
            val price = cursor.getDouble(2)
            val stock = cursor.getInt(3)
            val barcode = cursor.getString(4)
            val minStock = cursor.getInt(5)
            val valorTotal = price * stock

            lista.add(
                "ID: $id\n" +
                        "Producto: $name\n" +
                        "Precio: L. %.2f\n".format(price) +
                        "Stock: $stock\n" +
                        "Código: $barcode\n" +
                        "Stock mínimo: $minStock\n" +
                        "Valor en inventario: L. %.2f".format(valorTotal)
            )
        }

        cursor.close()
        return lista
    }

    fun actualizarProducto(
        id: Int,
        name: String,
        price: Double,
        stock: Int,
        barcode: String,
        minStock: Int
    ): Boolean {
        val db = writableDatabase
        val values = ContentValues()

        values.put("name", name)
        values.put("price", price)
        values.put("stock", stock)
        values.put("barcode", barcode)
        values.put("min_stock", minStock)

        val resultado = db.update(
            "products",
            values,
            "id = ?",
            arrayOf(id.toString())
        )

        verificarAlertaStock(db, id)

        return resultado > 0
    }

    fun eliminarProducto(id: Int): Boolean {
        val db = writableDatabase

        db.delete("alerts", "product_id = ?", arrayOf(id.toString()))
        db.delete("movements", "product_id = ?", arrayOf(id.toString()))

        val resultado = db.delete(
            "products",
            "id = ?",
            arrayOf(id.toString())
        )

        return resultado > 0
    }

    fun registrarMovimiento(
        productId: Int,
        qty: Int,
        type: String,
        date: String,
        notes: String
    ): String {
        val db = writableDatabase

        val stockActual = obtenerStockProducto(productId)

        if (stockActual == null) {
            return "El producto no existe"
        }

        val tipo = type.uppercase()
        val nuevoStock: Int

        if (tipo == "ENTRADA") {
            nuevoStock = stockActual + qty
        } else {
            if (qty > stockActual) {
                return "No hay suficiente stock para realizar la salida"
            }
            nuevoStock = stockActual - qty
        }

        val valuesMovimiento = ContentValues()
        valuesMovimiento.put("product_id", productId)
        valuesMovimiento.put("qty", qty)
        valuesMovimiento.put("type", tipo)
        valuesMovimiento.put("date", date)
        valuesMovimiento.put("notes", notes)

        val resultadoMovimiento = db.insert("movements", null, valuesMovimiento)

        if (resultadoMovimiento == -1L) {
            return "No se pudo guardar el movimiento"
        }

        val valuesProducto = ContentValues()
        valuesProducto.put("stock", nuevoStock)

        db.update(
            "products",
            valuesProducto,
            "id = ?",
            arrayOf(productId.toString())
        )

        verificarAlertaStock(db, productId)

        return "Movimiento registrado correctamente"
    }

    private fun obtenerStockProducto(productId: Int): Int? {
        val db = readableDatabase

        val cursor = db.rawQuery(
            "SELECT stock FROM products WHERE id = ?",
            arrayOf(productId.toString())
        )

        var stock: Int? = null

        if (cursor.moveToFirst()) {
            stock = cursor.getInt(0)
        }

        cursor.close()
        return stock
    }

    fun obtenerMovimientos(): ArrayList<String> {
        val lista = ArrayList<String>()
        val db = readableDatabase

        val cursor = db.rawQuery("""
            SELECT movements.id, products.name, movements.qty, movements.type, movements.date, movements.notes
            FROM movements
            INNER JOIN products ON movements.product_id = products.id
            ORDER BY movements.id DESC
        """, null)

        while (cursor.moveToNext()) {
            val id = cursor.getInt(0)
            val producto = cursor.getString(1)
            val qty = cursor.getInt(2)
            val type = cursor.getString(3)
            val date = cursor.getString(4)
            val notes = cursor.getString(5)

            lista.add(
                "ID Movimiento: $id\n" +
                        "Producto: $producto\n" +
                        "Cantidad: $qty\n" +
                        "Tipo: $type\n" +
                        "Fecha: $date\n" +
                        "Notas: $notes"
            )
        }

        cursor.close()
        return lista
    }

    fun calcularValorTotalInventario(): Double {
        val db = readableDatabase

        val cursor = db.rawQuery(
            "SELECT SUM(price * stock) FROM products",
            null
        )

        var total = 0.0

        if (cursor.moveToFirst()) {
            total = cursor.getDouble(0)
        }

        cursor.close()
        return total
    }

    fun obtenerTop5Productos(): ArrayList<String> {
        val lista = ArrayList<String>()
        val db = readableDatabase

        val cursor = db.rawQuery("""
            SELECT name, price, stock, (price * stock) AS total
            FROM products
            ORDER BY total DESC
            LIMIT 5
        """, null)

        while (cursor.moveToNext()) {
            val name = cursor.getString(0)
            val price = cursor.getDouble(1)
            val stock = cursor.getInt(2)
            val total = cursor.getDouble(3)

            lista.add(
                "Producto: $name\n" +
                        "Precio: L. %.2f\n".format(price) +
                        "Stock: $stock\n" +
                        "Valor total: L. %.2f".format(total)
            )
        }

        cursor.close()
        return lista
    }

    private fun verificarAlertaStock(db: SQLiteDatabase, productId: Int) {
        val cursor = db.rawQuery(
            "SELECT name, stock, min_stock FROM products WHERE id = ?",
            arrayOf(productId.toString())
        )

        if (cursor.moveToFirst()) {
            val name = cursor.getString(0)
            val stock = cursor.getInt(1)
            val minStock = cursor.getInt(2)

            if (stock <= minStock) {
                val cursorAlerta = db.rawQuery(
                    "SELECT id FROM alerts WHERE product_id = ? AND status = 'ACTIVA'",
                    arrayOf(productId.toString())
                )

                if (!cursorAlerta.moveToFirst()) {
                    val values = ContentValues()
                    values.put("product_id", productId)
                    values.put("alert_type", "STOCK_MINIMO")
                    values.put(
                        "message",
                        "El producto $name alcanzó el stock mínimo. Stock actual: $stock"
                    )
                    values.put("date", System.currentTimeMillis().toString())
                    values.put("status", "ACTIVA")

                    db.insert("alerts", null, values)
                }

                cursorAlerta.close()
            } else {
                val values = ContentValues()
                values.put("status", "RESUELTA")

                db.update(
                    "alerts",
                    values,
                    "product_id = ? AND status = 'ACTIVA'",
                    arrayOf(productId.toString())
                )
            }
        }

        cursor.close()
    }

    fun obtenerAlertasActivas(): ArrayList<String> {
        val lista = ArrayList<String>()
        val db = readableDatabase

        val cursor = db.rawQuery("""
            SELECT alerts.id, products.name, alerts.message, alerts.status
            FROM alerts
            INNER JOIN products ON alerts.product_id = products.id
            WHERE alerts.status = 'ACTIVA'
            ORDER BY alerts.id DESC
        """, null)

        while (cursor.moveToNext()) {
            val id = cursor.getInt(0)
            val producto = cursor.getString(1)
            val mensaje = cursor.getString(2)
            val status = cursor.getString(3)

            lista.add(
                "ID Alerta: $id\n" +
                        "Producto: $producto\n" +
                        "Mensaje: $mensaje\n" +
                        "Estado: $status"
            )
        }

        cursor.close()
        return lista
    }
}