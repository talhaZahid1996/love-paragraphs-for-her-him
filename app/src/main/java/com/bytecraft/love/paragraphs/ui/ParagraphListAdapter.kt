package com.bytecraft.love.paragraphs.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bytecraft.love.paragraphs.R
import com.bytecraft.love.paragraphs.ads.ListAdPlan
import com.bytecraft.love.paragraphs.ads.ParagraphNativeRenderer
import com.bytecraft.love.paragraphs.data.Paragraph
import com.bytecraft.love.paragraphs.databinding.ItemNativeAdBinding
import com.bytecraft.love.paragraphs.databinding.ItemParagraphBinding
import com.bytecraft.love.paragraphs.text.NameInserter
import com.bytecraft.monetization.SlotNativeAds

/**
 * Paragraph previews (2 lines + word count + length badge). With [nativeAds] set, native ad rows
 * are interleaved by [ListAdPlan]; without it (favourites) the list has no ads.
 */
class ParagraphListAdapter(
    private val nativeAds: SlotNativeAds?,
    private val onClick: (Paragraph) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var rows: List<ListAdPlan.Row<Paragraph>> = emptyList()
    private var name: String = ""
    private var favourites: Set<String> = emptySet()

    fun submit(items: List<Paragraph>, partnerName: String, favouriteIds: Set<String>) {
        rows = if (nativeAds != null) ListAdPlan.build(items) else items.mapIndexed { i, p -> ListAdPlan.Row.Item(p, i) }
        name = partnerName
        favourites = favouriteIds
        @Suppress("NotifyDataSetChanged")
        notifyDataSetChanged()
    }

    /** Called when a slot's ad arrives. */
    fun onAdReady(slot: Int) {
        val position = rows.indexOfFirst { it is ListAdPlan.Row.Ad && it.slot == slot }
        if (position >= 0) notifyItemChanged(position)
    }

    override fun getItemCount(): Int = rows.size

    override fun getItemViewType(position: Int): Int =
        if (rows[position] is ListAdPlan.Row.Ad) TYPE_AD else TYPE_PARAGRAPH

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_AD) {
            AdHolder(ItemNativeAdBinding.inflate(inflater, parent, false))
        } else {
            ParagraphHolder(ItemParagraphBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is ListAdPlan.Row.Item -> (holder as ParagraphHolder).bind(row.value)
            is ListAdPlan.Row.Ad -> (holder as AdHolder).bind(row.slot)
        }
    }

    private inner class ParagraphHolder(private val b: ItemParagraphBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(p: Paragraph) {
            val ctx = b.root.context
            b.preview.text = NameInserter.apply(p.text, name)
            b.badge.setText(p.badge.label)
            b.wordCount.text = ctx.resources.getQuantityString(R.plurals.word_count, p.wordCount, p.wordCount)
            b.favouriteMark.visibility = if (p.id in favourites) View.VISIBLE else View.GONE
            b.root.setOnClickListener { onClick(p) }
        }
    }

    private inner class AdHolder(private val b: ItemNativeAdBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(slot: Int) {
            val ads = nativeAds ?: return
            ads.request(slot)
            val shown = ads.bind(slot, b.nativeAdView, ParagraphNativeRenderer)
            b.nativeAdView.visibility = if (shown) View.VISIBLE else View.GONE
        }
    }

    private companion object {
        const val TYPE_PARAGRAPH = 0
        const val TYPE_AD = 1
    }
}
