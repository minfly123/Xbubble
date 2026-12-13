package com.piizx.xbubble

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AppAdapter(
    private var items: List<AppItem>,
    private val onAppClick: (AppItem) -> Unit
) : RecyclerView.Adapter<AppAdapter.AppViewHolder>() {

    class AppViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon: ImageView = view.findViewById(R.id.ivAppIcon)
        val tvName: TextView = view.findViewById(R.id.tvAppName)
        val tvPkg: TextView = view.findViewById(R.id.tvPackageName)
        val btnOpen: Button = view.findViewById(R.id.btnOpenFloating)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app, parent, false)
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val item = items[position]
        holder.ivIcon.setImageDrawable(item.icon)
        holder.tvName.text = item.appName
        holder.tvPkg.text = item.packageName
        holder.itemView.setOnClickListener { onAppClick(item) }
        holder.btnOpen.setOnClickListener { onAppClick(item) }
    }

    override fun getItemCount(): Int = items.size

    fun updateList(newItems: List<AppItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}
