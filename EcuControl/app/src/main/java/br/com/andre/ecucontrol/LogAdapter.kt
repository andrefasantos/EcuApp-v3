package br.com.andre.ecucontrol

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import br.com.andre.ecucontrol.databinding.ItemLogBinding

class LogAdapter : RecyclerView.Adapter<LogAdapter.VH>() {

    private val items = ArrayList<LogEntry>()

    fun submit(list: List<LogEntry>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemLogBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    class VH(private val b: ItemLogBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(e: LogEntry) {
            val head = if (e.topic.isBlank()) {
                "[${e.time}] ${e.kind}"
            } else {
                "[${e.time}] ${e.kind}  ${e.topic}"
            }
            b.tvHead.text = head
            b.tvPayload.text = e.payload
        }
    }
}
