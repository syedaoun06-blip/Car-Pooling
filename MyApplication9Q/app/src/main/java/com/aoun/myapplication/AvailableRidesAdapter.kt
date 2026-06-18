package com.aoun.myapplication

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import com.bumptech.glide.Glide
import androidx.recyclerview.widget.RecyclerView

class AvailableRidesAdapter(
    private val rides: List<Ride>,
    private val onBookClick: (Ride) -> Unit
) : RecyclerView.Adapter<AvailableRidesAdapter.RideViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RideViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_available_ride, parent, false)
        return RideViewHolder(view)
    }

    override fun onBindViewHolder(holder: RideViewHolder, position: Int) {
        holder.bind(rides[position])
    }

    override fun getItemCount(): Int = rides.size

    inner class RideViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivDriverPhoto: ImageView = itemView.findViewById(R.id.ivDriverPhoto)
        private val tvDriverName: TextView = itemView.findViewById(R.id.tvDriverName)
        private val tvRating: TextView = itemView.findViewById(R.id.tvRating)
        private val tvTotalRides: TextView = itemView.findViewById(R.id.tvTotalRides)
        private val tvFrom: TextView = itemView.findViewById(R.id.tvFrom)
        private val tvTo: TextView = itemView.findViewById(R.id.tvTo)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        private val tvSeats: TextView = itemView.findViewById(R.id.tvSeats)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        private val btnBook: Button = itemView.findViewById(R.id.btnBook)
        private val ivChat: ImageView = itemView.findViewById(R.id.ivChat)

        fun bind(ride: Ride) {
            tvDriverName.text = ride.driverName
            tvRating.text = ride.driverRating.toString()

            // Load driver photo using Glide
            if (ride.driverPhotoUrl != null) {
                Glide.with(itemView.context)
                    .load(ride.driverPhotoUrl)
                    .placeholder(R.drawable.ic_person)
                    .into(ivDriverPhoto)
            } else {
                ivDriverPhoto.setImageResource(R.drawable.ic_person)
            }

            tvTotalRides.text = "${ride.totalRides} Rides"
            tvFrom.text = ride.from
            tvTo.text = ride.to
            tvTime.text = ride.time
            tvSeats.text = "${ride.seats} seats"
            tvPrice.text = "$${ride.price.toInt()}"
            
            btnBook.setOnClickListener { onBookClick(ride) }

            ivChat.setOnClickListener {
                val intent = Intent(itemView.context, ChatActivity::class.java)
                intent.putExtra("RIDER_NAME", ride.driverName)
                intent.putExtra("RIDE_ID", ride.id)
                itemView.context.startActivity(intent)
            }
        }
    }
}