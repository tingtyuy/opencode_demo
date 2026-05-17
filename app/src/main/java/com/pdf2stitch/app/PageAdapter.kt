package com.pdf2stitch.app

import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.pdf2stitch.app.databinding.ItemPageThumbnailBinding

class PageAdapter(
    private val pages: List<Bitmap>,
    private val selected: BooleanArray
) : RecyclerView.Adapter<PageAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemPageThumbnailBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPageThumbnailBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val binding = holder.binding
        binding.imageView.setImageBitmap(pages[position])
        binding.pageNumber.text = "第 ${position + 1} 页"
        binding.checkBox.isChecked = selected[position]
        binding.checkBox.setOnCheckedChangeListener { _, isChecked ->
            selected[position] = isChecked
        }
        binding.root.setOnClickListener {
            binding.checkBox.isChecked = !binding.checkBox.isChecked
        }
    }

    override fun getItemCount() = pages.size
}
