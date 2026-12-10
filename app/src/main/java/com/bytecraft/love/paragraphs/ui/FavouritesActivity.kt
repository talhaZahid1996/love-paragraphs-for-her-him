package com.bytecraft.love.paragraphs.ui

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.bytecraft.love.paragraphs.R
import com.bytecraft.love.paragraphs.data.ParagraphFilter
import com.bytecraft.love.paragraphs.data.ParagraphRepository
import com.bytecraft.love.paragraphs.data.UserPrefs
import com.bytecraft.love.paragraphs.databinding.ActivityListBinding

/** Saved paragraphs of both audiences. No ads here. */
class FavouritesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListBinding
    private lateinit var prefs: UserPrefs
    private lateinit var adapter: ParagraphListAdapter
    private var ids: List<String> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = UserPrefs(this)
        binding.toolbar.setTitle(R.string.favourites_title)
        binding.toolbar.setNavigationOnClickListener { finish() }
        adapter = ParagraphListAdapter(nativeAds = null) { p ->
            startActivity(ReaderActivity.forFavourites(this, ids, p.id))
        }
        binding.list.layoutManager = LinearLayoutManager(this)
        binding.list.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        binding.loading.show()
        ParagraphRepository.preload(this) { content ->
            val favouriteIds = prefs.favouriteIds
            val favourites = ParagraphFilter.favourites(content.paragraphs, favouriteIds)
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                binding.loading.hide()
                ids = favourites.map { it.id }
                adapter.submit(favourites, prefs.partnerName, favouriteIds)
                binding.emptyState.visibility = if (favourites.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }
}
