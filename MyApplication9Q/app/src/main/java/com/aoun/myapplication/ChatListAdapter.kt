package com.aoun.myapplication

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class ChatListAdapter(
    private val chats: List<Chat>,
    private val onChatClick: (Chat) -> Unit
) : RecyclerView.Adapter<ChatListAdapter.ChatViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_chat_list, parent, false)
        return ChatViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        holder.bind(chats[position])
    }

    override fun getItemCount(): Int = chats.size

    inner class ChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivProfile: ImageView = itemView.findViewById(R.id.ivProfile)
        private val tvName: TextView = itemView.findViewById(R.id.tvName)
        private val tvLastMessage: TextView = itemView.findViewById(R.id.tvLastMessage)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)

        fun bind(chat: Chat) {
            tvName.text = chat.driverName
            tvLastMessage.text = chat.lastMessage
            tvTime.text = chat.time
            
            ivProfile.setPadding(0, 0, 0, 0)
            if (!chat.profilePic.isNullOrEmpty()) {
                try {
                    ivProfile.clearColorFilter()
                    val decodedString = android.util.Base64.decode(chat.profilePic, android.util.Base64.DEFAULT)
                    Glide.with(itemView.context)
                        .load(decodedString)
                        .circleCrop()
                        .placeholder(R.drawable.ic_person)
                        .error(R.drawable.ic_person)
                        .into(ivProfile)
                } catch (e: Exception) {
                    ivProfile.setImageResource(R.drawable.ic_person)
                    ivProfile.setPadding(8, 8, 8, 8)
                }
            } else {
                ivProfile.setImageResource(R.drawable.ic_person)
                ivProfile.setPadding(8, 8, 8, 8)
            }
            
            itemView.setOnClickListener { onChatClick(chat) }
        }
    }
}