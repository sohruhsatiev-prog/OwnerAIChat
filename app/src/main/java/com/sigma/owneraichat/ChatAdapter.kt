package com.sigma.owneraichat

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView

class ChatAdapter(
    private val context: Context,
    private val items: List<ChatMessage>,
    private var assistantName: String
) : BaseAdapter() {

    fun updateAssistantName(name: String) {
        assistantName = name
        notifyDataSetChanged()
    }

    override fun getCount(): Int = items.size

    override fun getItem(position: Int): ChatMessage = items[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_message, parent, false)
        val tvSender = view.findViewById<TextView>(R.id.tvSender)
        val tvBody = view.findViewById<TextView>(R.id.tvBody)

        val msg = getItem(position)
        val isUser = msg.role == "user"
        tvSender.text = if (isUser) "You" else assistantName
        tvSender.setTextColor(if (isUser) Color.parseColor("#81C784") else Color.parseColor("#90CAF9"))
        tvBody.setBackgroundColor(if (isUser) Color.parseColor("#1E3A2F") else Color.parseColor("#222222"))
        tvBody.text = msg.content

        return view
    }
}
