package com.rcmiku.ncmapi.api.search

enum class SearchType(val type: Int) {
    Song(1),
    Album(10),
    Artist(100),
    Playlist(1000),
    VoiceList(2000)
}
