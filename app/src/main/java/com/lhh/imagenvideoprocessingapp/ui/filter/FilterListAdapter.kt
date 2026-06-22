package com.lhh.imagenvideoprocessingapp.ui.filter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.lhh.imagenvideoprocessingapp.databinding.ItemMagicFilterBinding
import com.seu.magicfilter.filter.helper.MagicFilterType

class FilterListAdapter(
    private val filters: List<MagicFilterType> = PhotoFilterCatalog.filters,
    private val onFilterSelected: (MagicFilterType) -> Unit,
) : RecyclerView.Adapter<FilterListAdapter.FilterViewHolder>() {

    private var selected: MagicFilterType = filters.firstOrNull() ?: MagicFilterType.NONE

    fun setSelected(type: MagicFilterType) {
        if (selected == type) return
        val oldIndex = filters.indexOf(selected)
        val newIndex = filters.indexOf(type)
        selected = type
        if (oldIndex >= 0) notifyItemChanged(oldIndex)
        if (newIndex >= 0) notifyItemChanged(newIndex)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FilterViewHolder {
        val binding = ItemMagicFilterBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return FilterViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FilterViewHolder, position: Int) {
        holder.bind(filters[position], filters[position] == selected)
    }

    override fun getItemCount(): Int = filters.size

    inner class FilterViewHolder(
        private val binding: ItemMagicFilterBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(type: MagicFilterType, isSelected: Boolean) {
            val context = binding.root.context
            binding.textFilterName.text = MagicFilterHelper.label(context, type)
            val accent = MagicFilterHelper.accentColor(context, type)
            binding.colorSwatch.setBackgroundColor(accent)
            binding.selectedRing.isVisible = isSelected
            binding.root.setOnClickListener {
                if (type != selected) {
                    onFilterSelected(type)
                }
            }
        }
    }
}
