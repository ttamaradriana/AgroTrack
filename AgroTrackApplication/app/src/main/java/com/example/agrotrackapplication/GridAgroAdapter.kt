package com.example.agrotrackapplication

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.agrotrackapplication.model.AnimalItem
import com.example.agrotrackapplication.model.CultivoItem
import com.example.agrotrackapplication.model.ProductoInventario

class GridAgroAdapter(
    private val animales: List<AnimalItem>? = null,
    private val cultivos: List<CultivoItem>? = null,
    private val productos: List<ProductoInventario>? = null,
    private val mesActual: Int = 1,
    private val onAnimalClick: ((AnimalItem) -> Unit)? = null,
    private val onCultivoClick: ((CultivoItem) -> Unit)? = null,
    private val onProductoClick: ((ProductoInventario) -> Unit)? = null
) : RecyclerView.Adapter<GridAgroAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvEmoji: TextView = view.findViewById(R.id.tvGridEmoji)
        val tvNombre: TextView = view.findViewById(R.id.tvGridNombre)
        val tvProgreso: TextView = view.findViewById(R.id.tvGridProgreso)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_grid_agro, parent, false)
        return ViewHolder(vista)
    }

    private fun formatoM2(valor: Double): String {
        val entero = valor.toLong()
        return if (valor == entero.toDouble()) "$entero m²" else "$valor m²"
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        when {
            animales != null -> {
                val animal = animales[position]
                holder.tvEmoji.text = animal.emoji
                holder.tvNombre.text = animal.nombre
                val estado = if (animal.alimentadoHoy) "✓ Alimentado" else "○ Pendiente"
                holder.tvProgreso.text = "${animal.cantidad} uds. · $estado"
                holder.tvProgreso.setTextColor(
                    if (animal.alimentadoHoy) Color.parseColor("#2E7D32") else Color.parseColor("#E65100")
                )
                holder.itemView.setOnClickListener { onAnimalClick?.invoke(animal) }
            }
            cultivos != null -> {
                val cultivo = cultivos[position]
                holder.tvEmoji.text = cultivo.emoji
                holder.tvNombre.text = cultivo.nombre
                val fase = cultivo.obtenerFaseEnMes(mesActual)
                val riego = if (cultivo.regadoHoy) "✓ Regado" else "○ Pendiente"
                holder.tvProgreso.text = "${formatoM2(cultivo.metros)} · $riego • $fase"
                holder.tvProgreso.setTextColor(
                    if (fase == "Cosecha") Color.parseColor("#1B5E20") else Color.parseColor("#558B2F")
                )
                holder.itemView.setOnClickListener { onCultivoClick?.invoke(cultivo) }
            }
            productos != null -> {
                val prod = productos[position]
                holder.tvEmoji.text = prod.emoji
                holder.tvNombre.text = prod.nombre
                holder.tvProgreso.text = "${prod.cantidadRecogida} ${prod.unidad}"
                holder.tvProgreso.setTextColor(Color.parseColor("#1B5E20"))
                holder.itemView.setOnClickListener { onProductoClick?.invoke(prod) }
            }
        }
    }

    override fun getItemCount(): Int = animales?.size ?: cultivos?.size ?: productos?.size ?: 0
}