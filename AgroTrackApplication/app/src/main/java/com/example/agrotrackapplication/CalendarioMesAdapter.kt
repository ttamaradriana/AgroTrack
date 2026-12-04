package com.example.agrotrackapplication

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class DiaCalendarioUI(
    val dia: Int,                // 0 si es celda vacía antes del día 1
    val fechaIso: String,        // "2026-11-17"
    val etiquetaVerde: String?,  // Ej: "Cosecha" o "✓ Tareas"
    val etiquetaAviso: String?   // Ej: "Siembra" o "Evento"
) {
    val diaNumero: Int get() = dia
    val fechaCompleta: String get() = fechaIso
}

class CalendarioMesAdapter(
    private val dias: List<DiaCalendarioUI>,
    private var diaSeleccionado: Int = 0,
    private val onDiaClick: (DiaCalendarioUI) -> Unit
) : RecyclerView.Adapter<CalendarioMesAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val contenedor: LinearLayout = view.findViewById(R.id.contenedorDia)
        val tvNum: TextView = view.findViewById(R.id.tvNumeroDia)
        val tvVerde: TextView = view.findViewById(R.id.tvEtiquetaVerde)
        val tvAviso: TextView = view.findViewById(R.id.tvEtiquetaAviso)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_dia_calendario, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = dias[position]
        if (item.diaNumero == 0) {
            holder.tvNum.text = ""
            holder.tvVerde.visibility = View.GONE
            holder.tvAviso.visibility = View.GONE
            holder.contenedor.background = null
            holder.contenedor.setOnClickListener(null)
            return
        }

        holder.tvNum.text = item.diaNumero.toString()

        if (item.etiquetaVerde != null) {
            holder.tvVerde.visibility = View.VISIBLE
            holder.tvVerde.text = item.etiquetaVerde
        } else {
            holder.tvVerde.visibility = View.GONE
        }

        if (item.etiquetaAviso != null) {
            holder.tvAviso.visibility = View.VISIBLE
            holder.tvAviso.text = item.etiquetaAviso
        } else {
            holder.tvAviso.visibility = View.GONE
        }

        // Estilo tarjeta oscura seleccionada (como el día 30 en la captura)
        if (item.diaNumero == diaSeleccionado) {
            val fondoOscuro = GradientDrawable().apply {
                setColor(Color.parseColor("#2B2B2B"))
                cornerRadius = 24f
            }
            holder.contenedor.background = fondoOscuro
            holder.tvNum.setTextColor(Color.WHITE)
        } else {
            holder.contenedor.background = null
            // Domingos en rojo suave
            val esDomingo = (position + 1) % 7 == 0
            holder.tvNum.setTextColor(if (esDomingo) Color.parseColor("#D32F2F") else Color.parseColor("#212121"))
        }

        holder.contenedor.setOnClickListener {
            diaSeleccionado = item.diaNumero
            notifyDataSetChanged()
            onDiaClick(item)
        }
    }

    override fun getItemCount(): Int = dias.size
}