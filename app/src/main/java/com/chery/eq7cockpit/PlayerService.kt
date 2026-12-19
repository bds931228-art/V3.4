package com.chery.eq7cockpit

import android.app.*
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

/**
 * Simple local-music player.
 * - Files are prepared asynchronously (no main-thread blocking when a steering button is pressed).
 * - Uses AudioFocus, so it pauses/ducks for navigation prompts, calls and the app's own TTS alerts.
 */
class PlayerService : Service() {
    companion object {
        var title by mutableStateOf<String?>(null)
        var playing by mutableStateOf(false)
        fun send(c: Context, action: String) = ContextCompat.startForegroundService(
            c, Intent(c, PlayerService::class.java).setAction(action))
    }

    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val player = MediaPlayer()
    private lateinit var session: MediaSession
    private lateinit var audioManager: AudioManager
    private var focusRequest: AudioFocusRequest? = null

    private var tracks = listOf<Pair<Uri, String>>()
    private var index = 0
    private var prepared = false
    private var preparing = false
    private var resumeAfterFocus = false
    private var loadingTracks = false
    private var pendingAction: String? = null

    private val mediaAttrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                resumeAfterFocus = false
                pauseInternal()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                resumeAfterFocus = isPlayingSafe()
                pauseInternal()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> safe { player.setVolume(0.25f, 0.25f) }
            AudioManager.AUDIOFOCUS_GAIN -> {
                safe { player.setVolume(1f, 1f) }
                if (resumeAfterFocus) {
                    resumeAfterFocus = false
                    startInternal(needFocus = false)
                }
            }
        }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        session = MediaSession(this, "eq7").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = act("play")
                override fun onPause() = act("pause")
                override fun onSkipToNext() = act("next")
                override fun onSkipToPrevious() = act("prev")
            })
            isActive = true
        }
        player.setOnCompletionListener { act("next") }
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("media", "الوسائط", NotificationManager.IMPORTANCE_LOW))
    }

    override fun onStartCommand(i: Intent?, flags: Int, startId: Int): Int {
        startForeground(1, Notification.Builder(this, "media")
            .setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Chery eQ7 Cockpit").build())
        i?.action?.let { act(it) }
        return START_NOT_STICKY
    }

    private inline fun safe(block: () -> Unit) {
        try { block() } catch (_: Throwable) {}
    }

    private fun isPlayingSafe(): Boolean = try { prepared && player.isPlaying } catch (_: Throwable) { false }

    private fun requestFocus(): Boolean {
        val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(mediaAttrs)
            .setOnAudioFocusChangeListener(focusListener, main)
            .build()
            .also { focusRequest = it }
        return audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonFocus() {
        focusRequest?.let { req -> safe { audioManager.abandonAudioFocusRequest(req) } }
    }

    /** MediaStore query off the main thread; the action that triggered it runs when the list is ready. */
    private fun queryTracks(): List<Pair<Uri, String>> {
        val list = mutableListOf<Pair<Uri, String>>()
        try {
            val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            contentResolver.query(base, arrayOf("_id", "title"), "is_music != 0", null, "title")?.use { c ->
                while (c.moveToNext()) list += Uri.withAppendedPath(base, c.getString(0)) to (c.getString(1) ?: "--")
            }
        } catch (_: Throwable) {}
        return list
    }

    private fun open(i: Int) {
        if (tracks.isEmpty()) return
        index = ((i % tracks.size) + tracks.size) % tracks.size
        prepared = false
        preparing = true
        try {
            player.reset()
            player.setAudioAttributes(mediaAttrs)
            player.setDataSource(this, tracks[index].first)
            player.setOnPreparedListener { mp ->
                preparing = false
                prepared = true
                title = tracks[index].second
                if (requestFocus()) safe { mp.setVolume(1f, 1f); mp.start() }
                publish()
            }
            player.setOnErrorListener { _, _, _ ->
                preparing = false
                prepared = false
                title = "تعذر تشغيل الملف"
                publish()
                true
            }
            player.prepareAsync()
        } catch (_: Throwable) {
            preparing = false
            prepared = false
            title = "تعذر تشغيل الملف"
            publish()
        }
    }

    private fun startInternal(needFocus: Boolean = true) {
        if (!prepared) return
        if (needFocus && !requestFocus()) return
        safe { player.setVolume(1f, 1f); player.start() }
        publish()
    }

    private fun pauseInternal() {
        safe { if (player.isPlaying) player.pause() }
        publish()
    }

    private fun act(action: String) {
        if (tracks.isEmpty()) {
            pendingAction = action
            if (loadingTracks) return
            loadingTracks = true
            io.execute {
                val list = queryTracks()
                main.post {
                    tracks = list
                    loadingTracks = false
                    val a = pendingAction
                    pendingAction = null
                    if (tracks.isEmpty()) {
                        title = "لا توجد ملفات صوت"
                        playing = false
                    } else if (a != null) {
                        perform(a)
                    }
                }
            }
            return
        }
        perform(action)
    }

    private fun perform(action: String) {
        when (action) {
            "next" -> open(index + 1)
            "prev" -> open(index - 1)
            "pause" -> { resumeAfterFocus = false; pauseInternal() }
            "play" -> if (prepared) startInternal() else if (!preparing) open(index)
            "toggle" -> when {
                isPlayingSafe() -> { resumeAfterFocus = false; pauseInternal() }
                prepared -> startInternal()
                !preparing -> open(index)
            }
        }
        publish()
    }

    private fun publish() {
        playing = isPlayingSafe()
        val pos = try { if (prepared) player.currentPosition.toLong() else 0L } catch (_: Throwable) { 0L }
        session.setPlaybackState(PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or
                PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS)
            .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, pos, 1f).build())
    }

    override fun onDestroy() {
        playing = false
        abandonFocus()
        io.shutdown()
        player.release()
        session.release()
        super.onDestroy()
    }
}
