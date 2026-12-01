package com.cse322.homeappliances

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.cse322.homeappliances.databinding.ItemDoorLogBinding

class DoorLogAdapter(
    private val items: MutableList<DoorLogEntry>
) : RecyclerView.Adapter<DoorLogAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemDoorLogBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDoorLogBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = items[position]
        val ctx = holder.itemView.context
        holder.binding.tvEventState.text = entry.state
        holder.binding.tvEventTime.text = entry.timestamp
        val colorRes = if (entry.state == "OPEN") R.color.status_amber else R.color.status_green
        holder.binding.tvEventState.setTextColor(ContextCompat.getColor(ctx, colorRes))
    }

    override fun getItemCount(): Int = items.size

    fun addTop(entry: DoorLogEntry) {
        items.add(0, entry)
        notifyItemInserted(0)
    }

    fun clearAll() {
        val count = items.size
        items.clear()
        notifyItemRangeRemoved(0, count)
    }
}
