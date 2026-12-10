package com.bytecraft.love.paragraphs.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bytecraft.love.paragraphs.R
import com.bytecraft.love.paragraphs.ads.AppAds
import com.bytecraft.love.paragraphs.data.Audience
import com.bytecraft.love.paragraphs.data.ParagraphFilter
import com.bytecraft.love.paragraphs.data.ParagraphRepository
import com.bytecraft.love.paragraphs.data.Topic
import com.bytecraft.love.paragraphs.data.UserPrefs
import com.bytecraft.love.paragraphs.databinding.ActivityMainBinding
import com.bytecraft.love.paragraphs.databinding.HeaderHomeBinding
import com.bytecraft.love.paragraphs.databinding.ItemTopicBinding

/** Home: For Her | For Him switch, then the eight topic cards. The switch carries the session's one interstitial. */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: UserPrefs
    private val topicAdapter = TopicAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = UserPrefs(this)

        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.menuFavourites -> startActivity(Intent(this, FavouritesActivity::class.java))
                R.id.menuSettings -> startActivity(Intent(this, SettingsActivity::class.java))
            }
            true
        }

        binding.topicList.layoutManager = LinearLayoutManager(this)
        binding.topicList.adapter = ConcatAdapter(HeaderAdapter(), topicAdapter)

        ParagraphRepository.preload(this) { all ->
            runOnUiThread {
                if (!isDestroyed) topicAdapter.setCounts(all.let { list ->
                    Audience.entries.associateWith { ParagraphFilter.countsByTopic(list, it) }
                })
            }
        }

        // Normally Splash already ran UMP; after a process restore straight into Home this runs it once.
        AppAds.start(this)
        AppAds.preloadAudienceSwitchInterstitial()
    }

    private inner class HeaderAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = 1
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val b = HeaderHomeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            b.audienceToggle.check(if (prefs.audience == Audience.HER) R.id.btnHer else R.id.btnHim)
            b.audienceToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
                if (!isChecked) return@addOnButtonCheckedListener
                val chosen = if (checkedId == R.id.btnHim) Audience.HIM else Audience.HER
                if (chosen == prefs.audience) return@addOnButtonCheckedListener
                prefs.audience = chosen
                topicAdapter.refresh()
                AppAds.onAudienceSwitched(this@MainActivity)
            }
            return object : RecyclerView.ViewHolder(b.root) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
    }

    private inner class TopicAdapter : RecyclerView.Adapter<TopicAdapter.Holder>() {
        private var counts: Map<Audience, Map<Topic, Int>> = emptyMap()

        fun setCounts(value: Map<Audience, Map<Topic, Int>>) {
            counts = value
            refresh()
        }

        fun refresh() = notifyItemRangeChanged(0, itemCount)

        override fun getItemCount() = Topic.entries.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Holder(ItemTopicBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(Topic.entries[position], position)

        inner class Holder(private val b: ItemTopicBinding) : RecyclerView.ViewHolder(b.root) {
            fun bind(topic: Topic, position: Int) {
                b.topicNumber.text = getString(R.string.topic_number, position + 1)
                b.topicNumber.background = Expressive.shapeDrawable(
                    Expressive.shapeFor(topic),
                    getColor(R.color.coral_soft)
                )
                b.topicTitle.setText(topic.title)
                b.topicBlurb.setText(topic.blurb)
                val count = counts[prefs.audience]?.get(topic)
                b.topicCount.text = count?.let { resources.getQuantityString(R.plurals.topic_count, it, it) }.orEmpty()
                b.root.setOnClickListener {
                    startActivity(TopicActivity.intent(this@MainActivity, prefs.audience, topic))
                }
            }
        }
    }
}
