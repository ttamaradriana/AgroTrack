package com.example.agrotrackapplication

import android.content.Context
import com.example.agrotrackapplication.model.AnimalItem
import com.example.agrotrackapplication.model.CultivoItem
import com.example.agrotrackapplication.model.ProductoInventario
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AgroStorage(context: Context) {

    private val prefs = context.getSharedPreferences("agrotrack_v3_prefs", Context.MODE_PRIVATE)
    private val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun obtenerFechaHoy(): String = formatoFecha.format(Date())
    fun obtenerMesActual(): Int = Calendar.getInstance().get(Calendar.MONTH) + 1

    fun obtenerIdsAnimalesElegidos(): MutableSet<String> {
        val guardados = prefs.getStringSet("elegidos_animales", null)
        return guardados?.toMutableSet() ?: mutableSetOf("1", "2")
    }

    fun agregarAnimalElegido(id: Int) {
        val set = obtenerIdsAnimalesElegidos()
        set.add(id.toString())
        prefs.edit().putStringSet("elegidos_animales", set).apply()
    }

    fun eliminarAnimalElegido(id: Int) {
        val set = obtenerIdsAnimalesElegidos()
        set.remove(id.toString())
        prefs.edit().putStringSet("elegidos_animales", set).apply()
        prefs.edit().remove("cant_a_$id").apply()
    }

    fun obtenerIdsCultivosElegidos(): MutableSet<String> {
        val guardados = prefs.getStringSet("elegidos_cultivos", null)
        return guardados?.toMutableSet() ?: mutableSetOf("1", "4")
    }

    fun agregarCultivoElegido(id: Int) {
        val set = obtenerIdsCultivosElegidos()
        set.add(id.toString())
        prefs.edit().putStringSet("elegidos_cultivos", set).apply()
    }

    fun eliminarCultivoElegido(id: Int) {
        val set = obtenerIdsCultivosElegidos()
        set.remove(id.toString())
        prefs.edit().putStringSet("elegidos_cultivos", set).apply()
        prefs.edit().remove("ha_c_$id").apply()
    }

    fun guardarCantidadAnimal(animalId: Int, cantidad: Int) {
        prefs.edit().putInt("cant_a_$animalId", cantidad.coerceAtLeast(0)).apply()
    }

    fun guardarMetrosCultivo(cultivoId: Int, metros: Double) {
        prefs.edit().putFloat("ha_c_$cultivoId", metros.coerceAtLeast(0.0).toFloat()).apply()
    }

    fun obtenerIdsInventarioOcultos(): MutableSet<String> {
        return prefs.getStringSet("inv_ocultos", emptySet())?.toMutableSet() ?: mutableSetOf()
    }

    fun ocultarProductoInventario(nombreProducto: String) {
        val set = obtenerIdsInventarioOcultos()
        set.add(nombreProducto)
        prefs.edit().putStringSet("inv_ocultos", set).apply()
    }

    fun restaurarProductoInventario(nombreProducto: String) {
        val set = obtenerIdsInventarioOcultos()
        set.remove(nombreProducto)
        prefs.edit().putStringSet("inv_ocultos", set).apply()
    }

    fun cargarEstados(
        animales: List<AnimalItem>,
        cultivos: List<CultivoItem>,
        inventario: List<ProductoInventario>,
        fecha: String = obtenerFechaHoy()
    ) {
        for (a in animales) {
            a.cantidad = prefs.getInt("cant_a_${a.id}", a.cantidad)
            a.alimentadoHoy = prefs.getBoolean("f_${fecha}_a_${a.id}_alim", false)
            a.vacunado = prefs.getBoolean("perm_a_${a.id}_vac", false)
        }
        for (c in cultivos) {
            c.metros = prefs.getFloat("ha_c_${c.id}", c.metros.toFloat()).toDouble()
            c.regadoHoy = prefs.getBoolean("f_${fecha}_c_${c.id}_riego", false)
            c.podado = prefs.getBoolean("perm_c_${c.id}_poda", false)
        }
        for (p in inventario) {
            p.cantidadRecogida = prefs.getInt("inv_${p.nombre}", p.cantidadRecogida)
        }
    }

    fun guardarAlimentacion(animalId: Int, estado: Boolean, fecha: String = obtenerFechaHoy()) {
        prefs.edit().putBoolean("f_${fecha}_a_${animalId}_alim", estado).apply()
    }

    fun guardarVacuna(animalId: Int, estado: Boolean) {
        prefs.edit().putBoolean("perm_a_${animalId}_vac", estado).apply()
    }

    fun guardarRiego(cultivoId: Int, estado: Boolean, fecha: String = obtenerFechaHoy()) {
        prefs.edit().putBoolean("f_${fecha}_c_${cultivoId}_riego", estado).apply()
    }

    fun guardarPoda(cultivoId: Int, estado: Boolean) {
        prefs.edit().putBoolean("perm_c_${cultivoId}_poda", estado).apply()
    }

    fun sumarStockInventario(nombreProducto: String, cantidad: Int, inventario: List<ProductoInventario>) {
        val prod = inventario.find { it.nombre == nombreProducto } ?: return
        prod.cantidadRecogida = (prod.cantidadRecogida + cantidad).coerceAtLeast(0)
        prefs.edit().putInt("inv_${prod.nombre}", prod.cantidadRecogida).apply()
    }

    fun calcularPorcentajeAnimales(elegidos: List<AnimalItem>): Int {
        if (elegidos.isEmpty()) return 0
        val total = elegidos.size * 2
        val hechos = elegidos.sumOf { (if (it.alimentadoHoy) 1 else 0) + (if (it.vacunado) 1 else 0) }
        return (hechos * 100) / total
    }

    fun calcularPorcentajeCultivos(elegidos: List<CultivoItem>): Int {
        if (elegidos.isEmpty()) return 0
        val total = elegidos.size * 2
        val hechos = elegidos.sumOf { (if (it.regadoHoy) 1 else 0) + (if (it.podado) 1 else 0) }
        return (hechos * 100) / total
    }

    fun obtenerNotificacionesPendientes(animalesElegidos: List<AnimalItem>, cultivosElegidos: List<CultivoItem>): String {
        val avisos = mutableListOf<String>()
        for (a in animalesElegidos) {
            if (!a.vacunado) {
                avisos.add("💉 Vacuna pendiente: ${a.nombre} (${a.vacunaInfo})")
            }
        }
        for (c in cultivosElegidos) {
            if (!c.podado) {
                avisos.add("✂️ Poda pendiente: ${c.nombre} (${c.podaInfo})")
            }
        }
        return if (avisos.isEmpty()) "✓ Todas las vacunas y podas están al día." else avisos.joinToString("\n")
    }
}