package com.ryuk.app

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ChatAdapter(
    private val items: List<Msg>,
    private var fontColor: Int,
    private var fontSizeSp: Float
) : RecyclerView.Adapter<ChatAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val text: TextView = v.findViewById(R.id.msgText)
    }

    override fun getItemViewType(position: Int): Int = if (items[position].role == "user") 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val layout = if (viewType == 1) R.layout.item_msg_user else R.layout.item_msg_ai
        val v = LayoutInflater.from(parent.context).inflate(layout, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.text.text = items[position].content
        holder.text.setTextColor(fontColor)
        holder.text.textSize = fontSizeSp
    }

    override fun getItemCount(): Int = items.size

    fun updateStyle(color: Int, sizeSp: Float) {
        fontColor = color
        fontSizeSp = sizeSp
        notifyDataSetChanged()
    }
}
