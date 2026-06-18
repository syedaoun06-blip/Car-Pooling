package com.aoun.myapplication

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class RideAdapter(
    private val rides: List<Ride>,
    private val onItemClick: (Ride) -> Unit
) : RecyclerView.Adapter<RideAdapter.RideViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RideViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_ride, parent, false)
        return RideViewHolder(view)
    }

    override fun onBindViewHolder(holder: RideViewHolder, position: Int) {
        holder.bind(rides[position])
    }

    override fun getItemCount(): Int = rides.size

    inner class RideViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        private val tvFrom: TextView = itemView.findViewById(R.id.tvFrom)
        private val tvTo: TextView = itemView.findViewById(R.id.tvTo)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        private val tvSeats: TextView = itemView.findViewById(R.id.tvSeats)
        private val ivChat: ImageView = itemView.findViewById(R.id.ivChat)

        fun bind(ride: Ride) {
            val isPast = try {
                val sdf12 = java.text.SimpleDateFormat("dd/MM/yyyy hh:mm a", java.util.Locale.getDefault())
                val rideDateTime = sdf12.parse("${ride.date} ${ride.time}")
                rideDateTime?.before(java.util.Date()) ?: false
            } catch (e1: Exception) {
                try {
                    val sdf24 = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                    val rideDateTime = sdf24.parse("${ride.date} ${ride.time}")
                    rideDateTime?.before(java.util.Date()) ?: false
                } catch (e2: Exception) {
                    false
                }
            }

            val resolvedStatus = if (isPast) {
                if (ride.status == "Confirmed") "Completed" else "Expired"
            } else {
                ride.status
            }

            tvStatus.text = resolvedStatus
            
            val (bgColor, textColor) = when (resolvedStatus) {
                "Confirmed" -> "#E8F5E9" to "#2E7D32"
                "Completed" -> "#E0E0E0" to "#616161"
                "Available" -> "#FFF9C4" to "#FBC02D"
                "Expired" -> "#FFEBEE" to "#C62828"
                else -> "#E0E0E0" to "#616161"
            }
            tvStatus.setBackgroundColor(android.graphics.Color.parseColor(bgColor))
            tvStatus.setTextColor(android.graphics.Color.parseColor(textColor))

            tvDate.text = ride.date
            tvFrom.text = ride.from
            tvTo.text = ride.to
            tvTime.text = ride.time
            tvSeats.text = "${ride.seats} seats"
            
            itemView.setOnClickListener { onItemClick(ride) }
            
            ivChat.setOnClickListener {
                val intent = Intent(itemView.context, ChatActivity::class.java)
                intent.putExtra("RIDER_NAME", ride.driverName)
                intent.putExtra("RIDE_ID", ride.id)
                itemView.context.startActivity(intent)
            }
        }
    }
}