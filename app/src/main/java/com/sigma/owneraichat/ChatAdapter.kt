package com.sigma.owneraichat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView

class ChatAdapter(
    private val context: Context,
    private val items: List<ChatMessage>,
    private var assistantName: String,
    private var aiAvatar: Bitmap
) : BaseAdapter() {

    fun updateAssistant(name: String, avatar: Bitmap) {
        assistantName = name
        aiAvatar = avatar
        notifyDataSetChanged()
    }

    override fun getCount(): Int = items.size

    override fun getItem(position: Int): ChatMessage = items[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_message, parent, false)
        val ivAvatar = view.findViewById<ImageView>(R.id.ivMsgAvatar)
        val tvSender = view.findViewById<TextView>(R.id.tvSender)
        val tvBody = view.findViewById<TextView>(R.id.tvBody)

        val msg = getItem(position)
        val isUser = msg.role == "user"
        if (isUser) {
            ivAvatar.visibility = View.GONE
            tvSender.text = "You"
            tvSender.setTextColor(Color.parseColor("#7EE787"))
            tvBody.setBackgroundResource(R.drawable.bg_bubble_user)
        } else {
            ivAvatar.visibility = View.VISIBLE
            ivAvatar.setImageBitmap(aiAvatar)
            tvSender.text = assistantName
            tvSender.setTextColor(Color.parseColor("#38BDF8"))
            tvBody.setBackgroundResource(R.drawable.bg_bubble_ai)
        }
        tvBody.text = msg.content

        return view
    }
}
