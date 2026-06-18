package com.aoun.myapplication

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class OnboardingAdapter(
    private val onboardingItems: List<OnboardingItem>,
    private val onSkipClick: () -> Unit,
    private val onNextClick: (Int) -> Unit
) : RecyclerView.Adapter<OnboardingAdapter.OnboardingViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OnboardingViewHolder {
        return OnboardingViewHolder(
            LayoutInflater.from(parent.context).inflate(
                R.layout.item_onboarding,
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: OnboardingViewHolder, position: Int) {
        holder.bind(onboardingItems[position], position)
    }

    override fun getItemCount(): Int = onboardingItems.size

    inner class OnboardingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val tvSkip = view.findViewById<TextView>(R.id.tvSkip)
        private val ivIcon = view.findViewById<ImageView>(R.id.ivIcon)
        private val tvTitle = view.findViewById<TextView>(R.id.tvTitle)
        private val tvDescription = view.findViewById<TextView>(R.id.tvDescription)
        private val btnNext = view.findViewById<Button>(R.id.btnNext)
        private val dot1 = view.findViewById<View>(R.id.dot1)
        private val dot2 = view.findViewById<View>(R.id.dot2)
        private val dot3 = view.findViewById<View>(R.id.dot3)

        fun bind(item: OnboardingItem, position: Int) {
            ivIcon.setImageResource(item.iconRes)
            tvTitle.text = item.title
            tvDescription.text = item.description
            btnNext.text = item.buttonText
            
            dot1.setBackgroundResource(if (position == 0) R.drawable.dot_active else R.drawable.dot_inactive)
            dot2.setBackgroundResource(if (position == 1) R.drawable.dot_active else R.drawable.dot_inactive)
            dot3.setBackgroundResource(if (position == 2) R.drawable.dot_active else R.drawable.dot_inactive)

            tvSkip.visibility = if (position == onboardingItems.size - 1) View.GONE else View.VISIBLE
            tvSkip.setOnClickListener {
                onSkipClick()
            }

            btnNext.setOnClickListener {
                onNextClick(position)
            }
        }
    }
}