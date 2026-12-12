package es.rgmf.riegalgoandroid.ui

import androidx.annotation.StringRes
import es.rgmf.riegalgoandroid.R

enum class RieGalgoScreens(@StringRes val title: Int) {
    Start(title = R.string.app_name),
    Albums(title = R.string.albums_title),
    AlbumDetail(title = R.string.album_detail_title),
    User(title = R.string.user_title)
}