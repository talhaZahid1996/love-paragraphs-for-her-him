package com.bytecraft.love.paragraphs.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.bytecraft.love.paragraphs.BuildConfig
import com.bytecraft.love.paragraphs.data.Audience
import com.bytecraft.love.paragraphs.data.Paragraph
import com.bytecraft.love.paragraphs.data.ParagraphFilter
import com.bytecraft.love.paragraphs.data.ParagraphRepository
import com.bytecraft.love.paragraphs.data.Topic
import com.bytecraft.love.paragraphs.data.UserPrefs
import com.bytecraft.love.paragraphs.databinding.ActivityListBinding
import com.bytecraft.monetization.SlotNativeAds

/** One topic for one audience: previews with native ads after the 2nd preview, then every 4th. */
class TopicActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListBinding
    private lateinit var prefs: UserPrefs
    private lateinit var audience: Audience
    private lateinit var topic: Topic
    private lateinit var nativeAds: SlotNativeAds
    private lateinit var adapter: ParagraphListAdapter
    private var items: List<Paragraph> = emptyList()
    private var loaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = UserPrefs(this)
        audience = Audience.fromKey(intent.getStringExtra(EXTRA_AUDIENCE))
        topic = Topic.fromKey(intent.getStringExtra(EXTRA_TOPIC)) ?: Topic.LONG_LOVE

        binding.toolbar.setTitle(topic.title)
        binding.toolbar.setSubtitle(audience.label)
        binding.toolbar.setNavigationOnClickListener { finish() }

        nativeAds = SlotNativeAds(BuildConfig.AD_UNIT_TOPIC_LIST_NATIVE, maxAds = 4) { slot -> adapter.onAdReady(slot) }
        adapter = ParagraphListAdapter(nativeAds) { p ->
            startActivity(ReaderActivity.forTopic(this, audience, topic, p.id))
        }
        binding.list.layoutManager = LinearLayoutManager(this)
        binding.list.adapter = adapter
        binding.loading.show()
        ParagraphRepository.preload(this) { all ->
            val forTopic = ParagraphFilter.forTopic(all, audience, topic)
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                items = forTopic
                loaded = true
                binding.loading.hide()
                submit()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The name or favourites may have changed in the Reader.
        if (loaded) submit()
    }

    private fun submit() = adapter.submit(items, prefs.partnerName, prefs.favouriteIds)

    override fun onDestroy() {
        nativeAds.destroy()
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_AUDIENCE = "audience"
        private const val EXTRA_TOPIC = "topic"

        fun intent(context: Context, audience: Audience, topic: Topic): Intent =
            Intent(context, TopicActivity::class.java)
                .putExtra(EXTRA_AUDIENCE, audience.key)
                .putExtra(EXTRA_TOPIC, topic.key)
    }
}
