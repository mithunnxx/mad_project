package com.example.smartfoodtrackingmanagement.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.smartfoodtrackingmanagement.R
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FoodAdapter(private val list: List<Food>) :
    RecyclerView.Adapter<FoodAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.nameText)
        val expiry: TextView = view.findViewById(R.id.expiryText)
        val quantity: TextView = view.findViewById(R.id.quantityText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_food, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val food = list[position]
        holder.name.text = food.name
        holder.quantity.text = "Qty: ${food.quantity}"

        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
        val dateString = if (food.expiryTime > 0) sdf.format(Date(food.expiryTime)) else food.expiry
        holder.expiry.text = "Expiry: $dateString"

        val current = System.currentTimeMillis()
        if (food.expiryTime > 0) {
            if (food.expiryTime < current) {
                holder.name.setTextColor(Color.RED)
            } else if (food.expiryTime - current < 2 * 24 * 60 * 60 * 1000) {
                holder.name.setTextColor(Color.parseColor("#FFA500"))
            } else {
                holder.name.setTextColor(Color.parseColor("#00C853"))
            }
        } else {
            holder.name.setTextColor(Color.BLACK)
        }

        holder.itemView.setOnLongClickListener {
            FirebaseFirestore.getInstance()
                .collection("foods")
                .document(food.id)
                .delete()
            true
        }
    }

    override fun getItemCount() = list.size
}