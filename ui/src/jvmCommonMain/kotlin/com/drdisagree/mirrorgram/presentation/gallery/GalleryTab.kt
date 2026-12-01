package com.drdisagree.MirrorGram.presentation.gallery

import org.jetbrains.compose.resources.StringResource
import com.drdisagree.MirrorGram.resources.Res
import com.drdisagree.MirrorGram.resources.gallery_tab_albums
import com.drdisagree.MirrorGram.resources.gallery_tab_all
import com.drdisagree.MirrorGram.resources.gallery_tab_photos
import com.drdisagree.MirrorGram.resources.gallery_tab_videos

enum class GalleryTab(val labelRes: StringResource) {
    ALL(Res.string.gallery_tab_all),
    PHOTOS(Res.string.gallery_tab_photos),
    VIDEOS(Res.string.gallery_tab_videos),
    ALBUMS(Res.string.gallery_tab_albums)
}

