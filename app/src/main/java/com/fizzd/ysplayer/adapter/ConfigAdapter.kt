package com.fizzd.ysplayer.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.fizzd.ysplayer.R
import java.io.File

class ConfigAdapter(
    private val configs: MutableList<File>,
    private val currentConfig: String,
    private val onConfigClick: (String) -> Unit
) : RecyclerView.Adapter<ConfigAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val configName: TextView = view.findViewById(R.id.text_config_name)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_config, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val config = configs[position]
        val configName = config.nameWithoutExtension
        
        holder.configName.text = configName
        
        if (configName == currentConfig) {
            holder.itemView.setBackgroundColor(
                ContextCompat.getColor(holder.itemView.context, R.color.selected_config)
            )
            holder.configName.setTextColor(
                ContextCompat.getColor(holder.itemView.context, R.color.white)
            )
        } else {
            holder.itemView.setBackgroundColor(
                ContextCompat.getColor(holder.itemView.context, android.R.color.transparent)
            )
            holder.configName.setTextColor(
                ContextCompat.getColor(holder.itemView.context, R.color.black)
            )
        }
        
        holder.itemView.setOnClickListener {
            onConfigClick(configName)
        }
    }

    override fun getItemCount() = configs.size

    fun updateConfigs(newConfigs: List<File>, newCurrentConfig: String) {
        configs.clear()
        configs.addAll(newConfigs)
        notifyDataSetChanged()
    }
}

