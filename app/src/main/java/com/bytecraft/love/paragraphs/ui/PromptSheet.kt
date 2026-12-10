package com.bytecraft.love.paragraphs.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.FragmentActivity
import com.bytecraft.love.paragraphs.R
import com.bytecraft.love.paragraphs.databinding.SheetPromptBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

/**
 * Small cream bottom sheet for the soft update (Update / Later) and the notification explainer
 * (Allow / Not now). The answer goes to the host Activity as a fragment result under [REQUEST_KEY]:
 * [RESULT_KIND] and [RESULT_ACCEPTED] (false also when the sheet is swiped away).
 */
class PromptSheet : BottomSheetDialogFragment() {

    private var answered = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val b = SheetPromptBinding.inflate(inflater, container, false)
        val kind = requireArguments().getString(ARG_KIND)
        if (kind == KIND_SOFT_UPDATE) {
            b.sheetTitle.setText(R.string.soft_update_title)
            b.sheetBody.text = requireArguments().getString(ARG_MESSAGE).orEmpty()
                .ifBlank { getString(R.string.soft_update_default_message) }
            b.sheetPrimary.setText(R.string.update_action)
            b.sheetSecondary.setText(R.string.soft_update_later)
        } else {
            b.sheetTitle.setText(R.string.notify_sheet_title)
            b.sheetBody.setText(R.string.notify_sheet_body)
            b.sheetPrimary.setText(R.string.notify_sheet_allow)
            b.sheetSecondary.setText(R.string.notify_sheet_later)
        }
        b.sheetPrimary.setOnClickListener { answer(true) }
        b.sheetSecondary.setOnClickListener { answer(false) }
        return b.root
    }

    override fun onDestroy() {
        // Swiped away or back = "Later" / "Not now". A sheet torn down only for a configuration change
        // answers nothing; it is recreated.
        if (!answered && activity?.isChangingConfigurations != true) send(false)
        super.onDestroy()
    }

    private fun answer(accepted: Boolean) {
        send(accepted)
        dismissAllowingStateLoss()
    }

    private fun send(accepted: Boolean) {
        if (answered) return
        answered = true
        parentFragmentManager.setFragmentResult(
            REQUEST_KEY,
            bundleOf(RESULT_KIND to requireArguments().getString(ARG_KIND), RESULT_ACCEPTED to accepted)
        )
    }

    companion object {
        const val REQUEST_KEY = "prompt_sheet"
        const val RESULT_KIND = "kind"
        const val RESULT_ACCEPTED = "accepted"
        const val KIND_SOFT_UPDATE = "soft_update"
        const val KIND_NOTIFICATIONS = "notifications"
        private const val ARG_KIND = "kind"
        private const val ARG_MESSAGE = "message"
        private const val TAG = "PromptSheet"

        fun show(activity: FragmentActivity, kind: String, message: String? = null): Boolean {
            val manager = activity.supportFragmentManager
            if (manager.isStateSaved || manager.isDestroyed || manager.findFragmentByTag(TAG) != null) return false
            PromptSheet().apply { arguments = bundleOf(ARG_KIND to kind, ARG_MESSAGE to message) }.show(manager, TAG)
            return true
        }

        fun isShowing(activity: FragmentActivity): Boolean = activity.supportFragmentManager.findFragmentByTag(TAG) != null
    }
}
