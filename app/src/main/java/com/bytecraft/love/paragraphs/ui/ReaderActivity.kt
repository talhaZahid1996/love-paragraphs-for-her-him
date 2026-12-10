package com.bytecraft.love.paragraphs.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import com.bytecraft.love.paragraphs.R
import com.bytecraft.love.paragraphs.ads.AppAds
import com.bytecraft.love.paragraphs.data.Audience
import com.bytecraft.love.paragraphs.data.Paragraph
import com.bytecraft.love.paragraphs.data.ParagraphFilter
import com.bytecraft.love.paragraphs.data.ParagraphRepository
import com.bytecraft.love.paragraphs.data.UserPrefs
import com.bytecraft.love.paragraphs.databinding.ActivityReaderBinding
import com.bytecraft.love.paragraphs.prompts.ActionReturnTracker
import com.bytecraft.love.paragraphs.prompts.Prompt
import com.bytecraft.love.paragraphs.prompts.PromptPrefs
import com.bytecraft.love.paragraphs.prompts.PromptSequencer
import com.google.android.play.core.review.ReviewManagerFactory
import com.bytecraft.love.paragraphs.text.NameInserter

/**
 * Full paragraph in reading style with Copy / Share / Favourite / Previous / Next and the optional
 * name field, in a Material 3 Expressive floating toolbar with a Share FAB. No ads on this screen;
 * Share opens the share sheet directly.
 *
 * Coming back after a copy or share may bring ONE prompt ([PromptSequencer]): Play's in-app review after
 * the first such return, the notification explainer (Android 13+) after the second.
 */
class ReaderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReaderBinding
    private lateinit var prefs: UserPrefs
    private var items: List<Paragraph> = emptyList()
    private var index = 0

    private val current: Paragraph? get() = items.getOrNull(index)
    private val returns = ActionReturnTracker()
    private val main = Handler(Looper.getMainLooper())
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* asked once; nothing else to do */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReaderBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = UserPrefs(this)

        val content = ParagraphRepository.content(this)
        val all = content.paragraphs
        val topicKey = intent.getStringExtra(EXTRA_TOPIC)
        if (topicKey != null) {
            val audience = Audience.fromKey(intent.getStringExtra(EXTRA_AUDIENCE))
            items = ParagraphFilter.forTopic(all, audience, topicKey)
            binding.toolbar.title = content.topic(topicKey)?.title.orEmpty()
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

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnPrevious.setOnClickListener { move(-1) }
        binding.btnFavourite.setOnClickListener { toggleFavourite() }
        binding.btnNext.setOnClickListener { move(+1) }
        binding.btnCopy.setOnClickListener { copy() }
        binding.btnShare.setOnClickListener { share() }

        render()

        supportFragmentManager.setFragmentResultListener(PromptSheet.REQUEST_KEY, this) { _, result ->
            if (result.getString(PromptSheet.RESULT_KIND) == PromptSheet.KIND_NOTIFICATIONS &&
                result.getBoolean(PromptSheet.RESULT_ACCEPTED) &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (returns.onResume()) {
            val prefs = PromptPrefs(this)
            prefs.returnCount = prefs.returnCount + 1
            // Let the screen settle first; re-checked when it runs.
            main.postDelayed({ maybePrompt() }, PROMPT_DELAY_MS)
        }
    }

    override fun onStop() {
        returns.onStop()
        super.onStop()
    }

    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun maybePrompt() {
        if (isFinishing || isDestroyed || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        val prompts = PromptPrefs(this)
        val prompt = PromptSequencer.next(
            returnCount = prompts.returnCount,
            reviewDone = prompts.reviewDone,
            notificationsAsked = prompts.notificationsAsked,
            sdkInt = Build.VERSION.SDK_INT,
            notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED,
            blockedByOverlay = AppAds.isFullscreenAdShowing || AdGateDialog.isShowing(this) ||
                PromptSheet.isShowing(this)
        )
        when (prompt) {
            Prompt.REVIEW -> {
                prompts.reviewDone = true
                launchReview()
            }
            Prompt.NOTIFICATIONS -> {
                if (PromptSheet.show(this, PromptSheet.KIND_NOTIFICATIONS)) prompts.notificationsAsked = true
            }
            Prompt.NONE -> Unit
        }
    }

    /** Play decides whether the review card actually appears (quota); we ask once either way. */
    private fun launchReview() {
        val manager = ReviewManagerFactory.create(this)
        manager.requestReviewFlow().addOnCompleteListener { request ->
            if (!request.isSuccessful || isFinishing || isDestroyed) return@addOnCompleteListener
            manager.launchReviewFlow(this, request.result)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_INDEX, index)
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
        returns.onCopy()
        // Android 13+ shows its own copy confirmation.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
        }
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
        returns.onShare()
    }

    companion object {
        private const val EXTRA_AUDIENCE = "audience"
        private const val EXTRA_TOPIC = "topic"
        private const val EXTRA_IDS = "ids"
        private const val EXTRA_START_ID = "start_id"
        private const val STATE_INDEX = "index"
        private const val PROMPT_DELAY_MS = 600L

        fun forTopic(context: Context, audience: Audience, topicKey: String, startId: String): Intent =
            Intent(context, ReaderActivity::class.java)
                .putExtra(EXTRA_AUDIENCE, audience.key)
                .putExtra(EXTRA_TOPIC, topicKey)
                .putExtra(EXTRA_START_ID, startId)

        fun forFavourites(context: Context, ids: List<String>, startId: String): Intent =
            Intent(context, ReaderActivity::class.java)
                .putExtra(EXTRA_IDS, ids.toTypedArray())
                .putExtra(EXTRA_START_ID, startId)
    }
}
