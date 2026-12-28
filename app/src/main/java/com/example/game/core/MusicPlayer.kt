package com.example.game.core

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns

/**
 * Plays user-selected background music file (via zero-permission SAF picker) with looping & live volume.
 */
class MusicPlayer(private val context: Context) {
    private var player: MediaPlayer? = null
    private var loadedUri: String? = null
    private var volume = 0.75f
    private var muted = false
    private var isForeground = true

    fun applySettings(settings: GameSettings) {
        volume = settings.musicVolume.coerceIn(0f, 1f)
        muted = settings.isMuted
        val targetUri = settings.musicUri
        if (targetUri != loadedUri) {
            loadUri(targetUri)
        }
        applyVolume()
    }

    private fun loadUri(uriString: String?) {
        releasePlayer()
        loadedUri = uriString
        if (uriString.isNullOrBlank()) return
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setDataSource(context, Uri.parse(uriString))
            mp.isLooping = true
            mp.setOnPreparedListener { ready ->
                player = ready
                applyVolume()
                if (isForeground) {
                    try { ready.start() } catch (_: Throwable) {}
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                releasePlayer()
                true
            }
            mp.prepareAsync()
        } catch (_: Throwable) {
            releasePlayer()
        }
    }

    private fun applyVolume() {
        val v = if (muted) 0f else volume
        try {
            player?.setVolume(v, v)
        } catch (_: Throwable) {}
    }

    fun onResume() {
        isForeground = true
        try {
            player?.let { if (!it.isPlaying) it.start() }
        } catch (_: Throwable) {}
    }

    fun onPause() {
        isForeground = false
        try {
            player?.let { if (it.isPlaying) it.pause() }
        } catch (_: Throwable) {}
    }

    fun release() {
        releasePlayer()
    }

    private fun releasePlayer() {
        try {
            player?.stop()
        } catch (_: Throwable) {}
        try {
            player?.release()
        } catch (_: Throwable) {}
        player = null
    }

    companion object {
        fun queryDisplayName(context: Context, uri: Uri): String {
            return try {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    } ?: uri.lastPathSegment ?: "Audio track"
            } catch (_: Throwable) {
                uri.lastPathSegment ?: "Audio track"
            }
        }
    }
}
