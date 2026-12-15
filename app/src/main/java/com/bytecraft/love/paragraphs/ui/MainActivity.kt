package com.bytecraft.love.paragraphs.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlin.concurrent.thread
import com.bytecraft.love.paragraphs.R
import com.bytecraft.love.paragraphs.ads.AppAds
import com.bytecraft.love.paragraphs.config.ConfigDecision
import com.bytecraft.love.paragraphs.config.OurAppsSource
import com.bytecraft.love.paragraphs.config.SoftUpdatePrefs
import com.bytecraft.love.paragraphs.config.StoreLink
import com.bytecraft.love.paragraphs.data.Audience
import com.bytecraft.love.paragraphs.data.Content
import com.bytecraft.love.paragraphs.data.ParagraphFilter
import com.bytecraft.love.paragraphs.data.ParagraphRepository
import com.bytecraft.love.paragraphs.data.Topic
import com.bytecraft.love.paragraphs.data.UserPrefs
import com.bytecraft.love.paragraphs.databinding.ActivityMainBinding
import com.bytecraft.love.paragraphs.databinding.HeaderHomeBinding
import com.bytecraft.love.paragraphs.databinding.ItemOurAppTileBinding
import com.bytecraft.love.paragraphs.databinding.ItemTopicBinding

/** Home: "More apps from us" strip, For Her | For Him switch, then the eight topic cards. The switch carries the session's one interstitial. */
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

        ParagraphRepository.preload(this) { content ->
            runOnUiThread { if (!isDestroyed) topicAdapter.setContent(content) }
        }

        // Normally Splash already ran UMP; after a process restore straight into Home this runs it once.
        AppAds.start(this)
        AppAds.preloadAudienceSwitchInterstitial()

        // Optional update from Splash's remote config: Update opens the store, Later = quiet for 24 h.
        supportFragmentManager.setFragmentResultListener(PromptSheet.REQUEST_KEY, this) { _, result ->
            if (result.getString(PromptSheet.RESULT_KIND) != PromptSheet.KIND_SOFT_UPDATE) return@setFragmentResultListener
            if (result.getBoolean(PromptSheet.RESULT_ACCEPTED)) {
                StoreLink.open(this, intent.getStringExtra(EXTRA_STORE_URL))
            } else {
                SoftUpdatePrefs(this).laterAtMs = System.currentTimeMillis()
            }
        }
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_SOFT_UPDATE, false) &&
            ConfigDecision.softUpdateDue(System.currentTimeMillis(), SoftUpdatePrefs(this).laterAtMs)
        ) {
            PromptSheet.show(this, PromptSheet.KIND_SOFT_UPDATE, intent.getStringExtra(EXTRA_UPDATE_MESSAGE))
        }
    }

    companion object {
        const val EXTRA_SOFT_UPDATE = "soft_update"
        const val EXTRA_UPDATE_MESSAGE = "update_message"
        const val EXTRA_STORE_URL = "store_url"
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
            bindOurApps(b)
            return object : RecyclerView.ViewHolder(b.root) {}
        }

        /** "More apps from us" strip: loaded off the main thread; stays hidden if there is nothing to show. */
        private fun bindOurApps(b: HeaderHomeBinding) {
            b.ourAppsSeeAll.setOnClickListener {
                startActivity(Intent(this@MainActivity, OurAppsActivity::class.java))
            }
            thread(name = "our-apps-home", isDaemon = true) {
                val apps = runCatching { OurAppsSource.load(applicationContext) }.getOrDefault(emptyList())
                runOnUiThread {
                    if (isDestroyed || apps.isEmpty()) return@runOnUiThread
                    b.ourAppsStrip.removeAllViews()
                    for (app in apps) {
                        val tile = ItemOurAppTileBinding.inflate(layoutInflater, b.ourAppsStrip, false)
                        tile.appName.text = app.shortName
                        tile.root.contentDescription = getString(R.string.our_apps_open, app.name)
                        IconLoader.load(tile.appIcon, app.iconUrl, R.drawable.bg_our_app_placeholder)
                        tile.root.setOnClickListener { PlayStore.open(this@MainActivity, app.packageName) }
                        b.ourAppsStrip.addView(tile.root)
                    }
                    b.ourAppsSection.visibility = android.view.View.VISIBLE
                }
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
    }

    private inner class TopicAdapter : RecyclerView.Adapter<TopicAdapter.Holder>() {
        private var content: Content? = null
        private var counts: Map<String, Int> = emptyMap()
        private var topics: List<Topic> = emptyList()

        fun setContent(value: Content) {
            content = value
            refresh()
        }

        /** Topics in content order for the chosen audience; a topic with no paragraphs for it is hidden. */
        @android.annotation.SuppressLint("NotifyDataSetChanged") // the whole list can change on a switch
        fun refresh() {
            val c = content ?: return
            counts = ParagraphFilter.countsByTopic(c.paragraphs, prefs.audience)
            topics = ParagraphFilter.visibleTopics(c, prefs.audience)
            notifyDataSetChanged()
        }

        override fun getItemCount() = topics.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Holder(ItemTopicBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(topics[position], position)

        inner class Holder(private val b: ItemTopicBinding) : RecyclerView.ViewHolder(b.root) {
            fun bind(topic: Topic, position: Int) {
                b.topicNumber.text = getString(R.string.topic_number, position + 1)
                b.topicNumber.background = Expressive.shapeDrawable(
                    Expressive.shapeFor(topic.key),
                    getColor(R.color.coral_soft)
                )
                b.topicTitle.text = topic.title
                b.topicBlurb.text = topic.blurb
                b.topicBlurb.visibility = if (topic.blurb.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
                val count = counts[topic.key]
                b.topicCount.text = count?.let { resources.getQuantityString(R.plurals.topic_count, it, it) }.orEmpty()
                b.root.setOnClickListener {
                    startActivity(TopicActivity.intent(this@MainActivity, prefs.audience, topic.key))
                }
            }
        }
    }
}
