package com.fizzd.ysplayer.adapter

import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.fizzd.ysplayer.R
import com.fizzd.ysplayer.model.VideoItem
import java.io.File

class VideoAdapter(
    private val videos: MutableList<VideoItem>,
    private val onItemClick: (VideoItem) -> Unit,
    private val onEditClick: (VideoItem) -> Unit,
    private val onStartDrag: (VideoAdapter.ViewHolder) -> Unit
) : RecyclerView.Adapter<VideoAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val titleText: TextView = view.findViewById(R.id.text_title)
        val commentText: TextView = view.findViewById(R.id.text_comment)
        val pathText: TextView = view.findViewById(R.id.text_path)
        val editButton: ImageView = view.findViewById(R.id.btn_edit)
        val dragHandle: ImageView = view.findViewById(R.id.img_drag_handle)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_video, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val video = videos[position]
        
        holder.titleText.text = video.name
        holder.commentText.text = video.comments
        holder.pathText.text = video.videoPath
        
        holder.itemView.setOnClickListener {
            onItemClick(video)
        }
        
        holder.editButton.setOnClickListener {
            onEditClick(video)
        }
        
        holder.dragHandle.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                onStartDrag(holder)
            }
            false
        }
    }

    override fun getItemCount() = videos.size

    fun updateVideos(newVideos: List<VideoItem>) {
        videos.clear()
        videos.addAll(newVideos)
        notifyDataSetChanged()
    }

    fun moveItem(fromPosition: Int, toPosition: Int) {
        val item = videos.removeAt(fromPosition)
        videos.add(toPosition, item)
        
        // Update IDs to match new positions
        videos.forEachIndexed { index, videoItem ->
            videoItem.id = index
        }
        
        notifyItemMoved(fromPosition, toPosition)
    }
}

class VideoItemTouchHelperCallback(
    private val adapter: VideoAdapter
) : ItemTouchHelper.Callback() {

    override fun isLongPressDragEnabled() = false

    override fun isItemViewSwipeEnabled() = false

    override fun getMovementFlags(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder
    ): Int {
        val dragFlags = ItemTouchHelper.UP or ItemTouchHelper.DOWN
        return makeMovementFlags(dragFlags, 0)
    }

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder
    ): Boolean {
        adapter.moveItem(viewHolder.adapterPosition, target.adapterPosition)
        return true
    }

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
        // Not used
    }
}

