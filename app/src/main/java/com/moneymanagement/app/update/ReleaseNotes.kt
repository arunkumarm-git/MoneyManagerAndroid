package com.moneymanagement.app.update

import androidx.annotation.StringRes
import com.moneymanagement.app.R

data class ReleaseHighlight(
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
)

/**
 * Curated release highlights displayed inside the "What's New" dialog after updates
 * and accessible anytime from Settings -> About & Updates.
 */
object ReleaseNotes {
    val latestHighlights: List<ReleaseHighlight> = listOf(
        ReleaseHighlight(
            titleRes = R.string.whats_new_item_walkthrough_title,
            descriptionRes = R.string.whats_new_item_walkthrough_desc,
        ),
        ReleaseHighlight(
            titleRes = R.string.whats_new_item_back_title,
            descriptionRes = R.string.whats_new_item_back_desc,
        ),
        ReleaseHighlight(
            titleRes = R.string.whats_new_item_share_title,
            descriptionRes = R.string.whats_new_item_share_desc,
        ),
        ReleaseHighlight(
            titleRes = R.string.whats_new_item_perf_title,
            descriptionRes = R.string.whats_new_item_perf_desc,
        ),
        ReleaseHighlight(
            titleRes = R.string.whats_new_item_trust_title,
            descriptionRes = R.string.whats_new_item_trust_desc,
        ),
    )
}
