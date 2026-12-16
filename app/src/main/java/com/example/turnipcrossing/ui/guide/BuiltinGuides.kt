package com.example.turnipcrossing.ui.guide

import androidx.annotation.StringRes
import com.example.turnipcrossing.R

data class BuiltinGuide(
    val key: String,
    @param:StringRes val titleRes: Int,
    val images: List<String> = emptyList(),
    val videoUrl: String? = null,
    val linkUrl: String? = null,
    @param:StringRes val linkLabelRes: Int = R.string.open_link,
)

val BuiltinGuides = listOf(
    BuiltinGuide(
        key = "portal",
        titleRes = R.string.guide_portal,
        images = listOf("guide/portal_1.jpg", "guide/portal_2.jpg", "guide/portal_3.jpg"),
        videoUrl = "https://youtu.be/z8F1KiZ5VFM",
    ),
    BuiltinGuide(
        key = "time",
        titleRes = R.string.guide_time,
        images = listOf(
            "guide/time_1.jpg",
            "guide/time_2.jpg",
            "guide/time_3.jpg",
            "guide/time_4.jpg",
            "guide/time_5.jpg",
        ),
        videoUrl = "https://youtu.be/GXoG7lsivJI",
    ),
    BuiltinGuide(
        key = "source",
        titleRes = R.string.guide_source,
        linkUrl = "https://x.com/hiroton_ex/status/2123020908717916169?a=1c1NIZA84ovdXLQEXO4&s=20",
        linkLabelRes = R.string.open_source,
    ),
    BuiltinGuide(
        key = "playlist",
        titleRes = R.string.guide_playlist,
        linkUrl = "https://youtube.com/playlist?list=PLRTsldDWuD_8",
        linkLabelRes = R.string.open_playlist,
    ),
)
