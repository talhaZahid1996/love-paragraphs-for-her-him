package com.bytecraft.love.paragraphs.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.bytecraft.love.paragraphs.BuildConfig
import com.bytecraft.love.paragraphs.R
import com.bytecraft.love.paragraphs.ads.AppAds
import com.bytecraft.love.paragraphs.data.Audience
import com.bytecraft.love.paragraphs.data.Paragraph
import com.bytecraft.love.paragraphs.data.ParagraphFilter
import com.bytecraft.love.paragraphs.data.ParagraphRepository
import com.bytecraft.love.paragraphs.data.Topic
import com.bytecraft.love.paragraphs.data.UserPrefs
import com.bytecraft.love.paragraphs.databinding.ActivityReaderBinding
import com.bytecraft.love.paragraphs.text.NameInserter
import com.bytecraft.monetization.AnchoredBanner

/**
 * Full paragraph in reading style with Copy / Share / Favourite / Previous / Next and the optional
 * name field. Controls sit in a Material 3 Expressive floating toolbar with a Share FAB. Ads: the adaptive banner at the bottom, and the session's single interstitial when
 * leaving back to a topic list (see ReaderExitInterstitialPolicy). Share opens the share sheet
 * directly; nothing is shown in between.
 */
class ReaderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReaderBinding
    private lateinit var prefs: UserPrefs
    private lateinit var banner: AnchoredBanner
    private var items: List<Paragraph> = emptyList()
    private var index = 0
    private var fromTopicList = false

    private val current: Paragraph? get() = items.getOrNull(index)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReaderBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = UserPrefs(this)

        val all = ParagraphRepository.all(this)
        val topic = Topic.fromKey(intent.getStringExtra(EXTRA_TOPIC))
        if (topic != null) {
            val audience = Audience.fromKey(intent.getStringExtra(EXTRA_AUDIENCE))
            fromTopicList = true
            items = ParagraphFilter.forTopic(all, audience, topic)
            binding.toolbar.setTitle(topic.title)
            binding.toolbar.setSubtitle(audience.label)
        } else {
            val ids = intent.getStringArrayExtra(EXTRA_IDS).orEmpty().toSet()
            items = ParagraphFilter.favourites(all, ids)
            binding.toolbar.setTitle(R.string.favourites_title)
        }
        if (items.isEmpty()) {
            finish()
            return
        }
        index = savedInstanceState?.getInt(STATE_INDEX)
            ?: ParagraphFilter.indexOf(items, intent.getStringExtra(EXTRA_START_ID))
        index = index.coerceIn(0, items.lastIndex)

        binding.nameInput.setText(prefs.partnerName)
        binding.nameInput.doAfterTextChanged { editable ->
            prefs.partnerName = NameInserter.clean(editable?.toString())
            renderText()
        }

        binding.toolbar.setNavigationOnClickListener { leave() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = leave()
        })
        binding.btnPrevious.setOnClickListener { move(-1) }
        binding.btnFavourite.setOnClickListener { toggleFavourite() }
        binding.btnNext.setOnClickListener { move(+1) }
        binding.btnCopy.setOnClickListener { copy() }
        binding.btnShare.setOnClickListener { share() }

        render()

        banner = AnchoredBanner(this, binding.bannerContainer, BuildConfig.AD_UNIT_READER_BANNER)
        banner.load()
        if (AppAds.readerExitPolicy.shouldPreload()) AppAds.readerExitInterstitial.preload()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_INDEX, index)
    }

    override fun onDestroy() {
        if (::banner.isInitialized) banner.destroy()
        super.onDestroy()
    }

    private fun leave() {
        AppAds.leaveReader(this, returningToTopicList = fromTopicList) { finish() }
    }

    private fun move(delta: Int) {
        val target = index + delta
        if (target !in items.indices) return
        index = target
        render()
        binding.scroll.scrollTo(0, 0)
        // Expressive spring motion: the new page slides in from the side it came from.
        Expressive.springIn(binding.paragraph, delta * resources.displayMetrics.density * 32f)
    }

    private fun render() {
        val p = current ?: return
        binding.position.text = getString(R.string.reader_position, index + 1, items.size)
        binding.badge.setText(p.badge.label)
        binding.wordCount.text = resources.getQuantityString(R.plurals.word_count, p.wordCount, p.wordCount)
        binding.btnPrevious.isEnabled = index > 0
        binding.btnNext.isEnabled = index < items.lastIndex
        renderText()
        renderFavourite()
    }

    private fun renderText() {
        val p = current ?: return
        binding.paragraph.text = finalText(p)
    }

    private fun renderFavourite() {
        val p = current ?: return
        val button = binding.btnFavourite
        val favourite = prefs.isFavourite(p.id)
        button.setIconResource(if (favourite) R.drawable.ic_heart_filled else R.drawable.ic_heart)
        button.iconTint = getColorStateList(if (favourite) R.color.coral else R.color.action_text)
        val label = getString(if (favourite) R.string.action_unfavourite else R.string.action_favourite)
        button.contentDescription = label
        button.tooltipText = label
    }

    private fun finalText(p: Paragraph): String = NameInserter.apply(p.text, prefs.partnerName)

    private fun toggleFavourite() {
        val p = current ?: return
        val now = prefs.toggleFavourite(p.id)
        renderFavourite()
        Expressive.pop(binding.btnFavourite)
        Toast.makeText(
            this,
            if (now) R.string.saved_to_favourites else R.string.removed_from_favourites,
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun copy() {
        val p = current ?: return
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), finalText(p)))
        // Android 13+ shows its own copy confirmation.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
        }
        AppAds.onCopyOrShare()
    }

    private fun share() {
        val p = current ?: return
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, finalText(p))
        try {
            startActivity(Intent.createChooser(send, getString(R.string.share_chooser)))
        } catch (_: RuntimeException) {
            Toast.makeText(this, R.string.no_app_found, Toast.LENGTH_SHORT).show()
            return
        }
        AppAds.onCopyOrShare()
    }

    companion object {
        private const val EXTRA_AUDIENCE = "audience"
        private const val EXTRA_TOPIC = "topic"
        private const val EXTRA_IDS = "ids"
        private const val EXTRA_START_ID = "start_id"
        private const val STATE_INDEX = "index"

        fun forTopic(context: Context, audience: Audience, topic: Topic, startId: String): Intent =
            Intent(context, ReaderActivity::class.java)
                .putExtra(EXTRA_AUDIENCE, audience.key)
                .putExtra(EXTRA_TOPIC, topic.key)
                .putExtra(EXTRA_START_ID, startId)

        fun forFavourites(context: Context, ids: List<String>, startId: String): Intent =
            Intent(context, ReaderActivity::class.java)
                .putExtra(EXTRA_IDS, ids.toTypedArray())
                .putExtra(EXTRA_START_ID, startId)
    }
}
