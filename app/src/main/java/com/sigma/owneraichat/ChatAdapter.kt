package com.sigma.owneraichat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class ChatAdapter(
    private val context: Context,
    private val items: List<ChatMessage>,
    private var assistantName: String,
    private var aiAvatar: Bitmap
) : BaseAdapter() {

    private val codeFenceRegex = Regex("```([a-zA-Z0-9_-]*)\\n([\\s\\S]*?)```")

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
        val llCodeBlocks = view.findViewById<LinearLayout>(R.id.llCodeBlocks)

        val msg = getItem(position)
        val isUser = msg.role == "user"
        if (isUser) {
            ivAvatar.visibility = View.GONE
            tvSender.text = "You"
            tvSender.setTextColor(Color.parseColor("#7EE787"))
            tvBody.setBackgroundResource(R.drawable.bg_bubble_user)
            tvBody.text = msg.content
            tvBody.visibility = View.VISIBLE
            llCodeBlocks.visibility = View.GONE
        } else {
            ivAvatar.visibility = View.VISIBLE
            ivAvatar.setImageBitmap(aiAvatar)
            tvSender.text = assistantName
            tvSender.setTextColor(Color.parseColor("#38BDF8"))
            tvBody.setBackgroundResource(R.drawable.bg_card_dark)

            val matches = codeFenceRegex.findAll(msg.content).toList()
            if (matches.isEmpty()) {
                tvBody.text = msg.content
                tvBody.visibility = View.VISIBLE
                llCodeBlocks.visibility = View.GONE
            } else {
                val prose = codeFenceRegex.replace(msg.content, "").trim()
                if (prose.isNotEmpty()) {
                    tvBody.text = prose
                    tvBody.visibility = View.VISIBLE
                } else {
                    tvBody.visibility = View.GONE
                }
                llCodeBlocks.removeAllViews()
                llCodeBlocks.visibility = View.VISIBLE
                for (m in matches) {
                    val lang = m.groupValues[1].ifBlank { "code" }
                    val code = m.groupValues[2].trimEnd()
                    llCodeBlocks.addView(buildCodeCard(lang, code))
                }
            }
        }

        return view
    }

    private fun buildCodeCard(lang: String, code: String): View {
        val dp = context.resources.displayMetrics.density
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_code_block)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = (8 * dp).toInt()
            layoutParams = lp
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding((12 * dp).toInt(), (8 * dp).toInt(), (12 * dp).toInt(), (8 * dp).toInt())
        }
        val tvLang = TextView(context).apply {
            text = lang
            setTextColor(Color.parseColor("#8E9299"))
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val tvCopy = TextView(context).apply {
            text = "Copy"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 12f
            setOnClickListener {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("code", code))
                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
            }
        }
        header.addView(tvLang)
        header.addView(tvCopy)

        val divider = View(context).apply {
            setBackgroundColor(Color.parseColor("#20242A"))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (1 * dp).toInt())
        }

        val tvCode = TextView(context).apply {
            text = code
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#E4E6EB"))
            textSize = 12.5f
            setTextIsSelectable(true)
            setPadding((12 * dp).toInt(), (10 * dp).toInt(), (12 * dp).toInt(), (12 * dp).toInt())
        }

        card.addView(header)
        card.addView(divider)
        card.addView(tvCode)
        return card
    }
}
