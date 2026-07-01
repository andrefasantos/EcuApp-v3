package br.com.andre.ecucontrol

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.recyclerview.widget.RecyclerView
import br.com.andre.ecucontrol.databinding.ItemMachineBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MachineAdapter(
    private val onRelay: (Machine) -> Unit,
    private val onEdit: (Machine) -> Unit,
    private val onDelete: (Machine) -> Unit
) : RecyclerView.Adapter<MachineAdapter.VH>() {

    private val items = ArrayList<Machine>()

    var lastComm: Map<String, Long> = emptyMap()
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    fun submit(list: List<Machine>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemMachineBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    inner class VH(private val b: ItemMachineBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(m: Machine) {
            b.tvModelo.text = m.modelo.ifBlank { "(sem modelo)" }
            b.tvEmpresa.text = m.empresa.ifBlank { "—" }

            val sub = buildString {
                if (m.fabricante.isNotBlank()) append(m.fabricante)
                if (m.sn.isNotBlank()) {
                    if (isNotEmpty()) append("  •  ")
                    append("SN ${m.sn}")
                }
            }
            b.tvSub.text = if (sub.isBlank()) "—" else sub
            b.tvImei.text = "IMEI ${m.imei.ifBlank { "—" }}"

            val ts = lastComm[m.imei]
            b.tvLast.text = "Ultima comunicacao: " + if (ts == null) "sem dados" else relative(ts)

            b.btnRelay.setOnClickListener { onRelay(m) }
            b.root.setOnClickListener { onEdit(m) }
            b.btnMenu.setOnClickListener { anchor ->
                val pm = PopupMenu(anchor.context, anchor)
                pm.menu.add(0, 1, 0, "Editar")
                pm.menu.add(0, 2, 1, "Excluir")
                pm.setOnMenuItemClickListener { mi ->
                    when (mi.itemId) {
                        1 -> { onEdit(m); true }
                        2 -> { onDelete(m); true }
                        else -> false
                    }
                }
                pm.show()
            }
        }
    }

    private fun relative(ms: Long): String {
        val d = System.currentTimeMillis() - ms
        return when {
            d < 0 -> "agora"
            d < 60_000 -> "ha ${d / 1000}s"
            d < 3_600_000 -> "ha ${d / 60_000}min"
            d < 86_400_000 -> "ha ${d / 3_600_000}h"
            else -> SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(ms))
        }
    }
}
