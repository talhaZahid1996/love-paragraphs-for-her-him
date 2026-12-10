package com.bytecraft.love.paragraphs.ads

/**
 * The one interstitial of this app: at most once per session (process lifetime), shown only when
 * the user leaves the Reader back to a topic list after having copied or shared at least once in
 * this session. Never between Share and the share sheet, never on other screens.
 */
class ReaderExitInterstitialPolicy {
    var hasCopiedOrShared: Boolean = false
        private set
    var shownThisSession: Boolean = false
        private set

    fun onCopyOrShare() {
        hasCopiedOrShared = true
    }

    /** Worth loading an ad: it could still be shown this session. */
    fun shouldPreload(): Boolean = hasCopiedOrShared && !shownThisSession

    fun shouldShowOnExit(returningToTopicList: Boolean): Boolean =
        returningToTopicList && hasCopiedOrShared && !shownThisSession

    fun onShown() {
        shownThisSession = true
    }
}
