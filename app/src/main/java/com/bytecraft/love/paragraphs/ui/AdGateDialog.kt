package com.bytecraft.love.paragraphs.ui

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentActivity
import com.bytecraft.love.paragraphs.R
import com.bytecraft.love.paragraphs.databinding.DialogAdGateBinding

/**
 * Full-screen "Ad is loading" step before every interstitial (pattern from RomanticMessage T65a, restyled).
 * Not cancellable; its owner ([com.bytecraft.love.paragraphs.ads.AppAds]) closes it. A copy recreated by the
 * FragmentManager (rotation, process death) has no owner, so it closes itself at once and the user simply
 * stays on the screen.
 */
class AdGateDialog : DialogFragment() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isCancelable = false
        setStyle(STYLE_NO_FRAME, R.style.ThemeOverlay_Paragraphs_AdGate)
        if (savedInstanceState != null) dismissAllowingStateLoss()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        DialogAdGateBinding.inflate(inflater, container, false).root

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        super.onCreateDialog(savedInstanceState).apply { setCanceledOnTouchOutside(false) }

    companion object {
        private const val TAG = "AdGateDialog"

        /** False when the Activity cannot take a fragment right now. */
        fun show(activity: FragmentActivity): Boolean {
            val manager = activity.supportFragmentManager
            if (manager.isStateSaved || manager.isDestroyed) return false
            if (manager.findFragmentByTag(TAG) != null) return true
            AdGateDialog().show(manager, TAG)
            return true
        }

        fun dismiss(activity: FragmentActivity) {
            (activity.supportFragmentManager.findFragmentByTag(TAG) as? AdGateDialog)?.dismissAllowingStateLoss()
        }

        fun isShowing(activity: FragmentActivity): Boolean =
            activity.supportFragmentManager.findFragmentByTag(TAG) != null
    }
}
