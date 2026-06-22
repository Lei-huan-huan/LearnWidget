package com.lhh.imagenvideoprocessingapp.ui.collage

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lhh.imagenvideoprocessingapp.databinding.ItemLayoutTemplateBinding
import com.lhh.imagenvideoprocessingapp.domain.model.CollageLayoutTemplate

class LayoutTemplateAdapter(
    private val onClick: (CollageLayoutTemplate) -> Unit,
) : ListAdapter<CollageLayoutTemplate, LayoutTemplateAdapter.ViewHolder>(DiffCallback) {

    var selectedLayoutId: String = ""

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLayoutTemplateBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return ViewHolder(binding, onClick)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), selectedLayoutId)
    }

    class ViewHolder(
        private val binding: ItemLayoutTemplateBinding,
        private val onClick: (CollageLayoutTemplate) -> Unit,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CollageLayoutTemplate, selectedId: String) {
            binding.textTemplateName.text = item.name
            binding.textTemplateMeta.text = "${item.rows}×${item.cols}"
            binding.root.isSelected = item.id == selectedId
            binding.root.setOnClickListener { onClick(item) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<CollageLayoutTemplate>() {
        override fun areItemsTheSame(
            oldItem: CollageLayoutTemplate,
            newItem: CollageLayoutTemplate,
        ): Boolean = oldItem.id == newItem.id

        override fun areContentsTheSame(
            oldItem: CollageLayoutTemplate,
            newItem: CollageLayoutTemplate,
        ): Boolean = oldItem == newItem
    }
}
