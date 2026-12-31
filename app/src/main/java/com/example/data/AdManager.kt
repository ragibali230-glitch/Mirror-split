package com.example.data

/**
 * Balanced AdMob hook abstraction.
 * Keeps ad hooks cleanly separated so Google Mobile Ads SDK can be dropped in later
 * while keeping every UI interaction smooth and testable right now.
 */
enum class AdSlotType {
    INTERSTITIAL,
    REWARDED_REVIVE
}

data class ActiveAdPrompt(
    val type: AdSlotType,
    val title: String,
    val subtitle: String,
    val durationSec: Int
)

class AdManager {
    /** Strictly every 5 completed runs/levels — never interrupts active gameplay. */
    fun shouldShowInterstitial(completedRuns: Int): Boolean {
        return completedRuns > 0 && completedRuns % 5 == 0
    }

    fun createInterstitialPrompt(): ActiveAdPrompt {
        return ActiveAdPrompt(
            type = AdSlotType.INTERSTITIAL,
            title = "Sponsor Break",
            subtitle = "AdMob interstitial hook (runs % 5 == 0)",
            durationSec = 2
        )
    }

    fun createRewardedRevivePrompt(): ActiveAdPrompt {
        return ActiveAdPrompt(
            type = AdSlotType.REWARDED_REVIVE,
            title = "Rewarded Revive",
            subtitle = "AdMob rewarded hook · Shield granted on finish",
            durationSec = 2
        )
    }
}
