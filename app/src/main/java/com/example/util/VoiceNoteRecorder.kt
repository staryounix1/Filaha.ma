package com.example.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * Lightweight Android MediaRecorder + MediaPlayer helper for voice notes
 * stored inside app cacheDir (.m4a AAC). No broad storage permissions required.
 */
class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L

    var isRecording: Boolean = false
        private set

    fun startRecording(): Result<File> = runCatching {
        stopRecording()
        stopPlayback()
        val outDir = File(context.cacheDir, "voice_notes").apply { mkdirs() }
        val file = File(outDir, "vn_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(64_000)
            setAudioSamplingRate(22_050)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = mr
        currentFile = file
        startTimeMs = System.currentTimeMillis()
        isRecording = true
        file
    }.onFailure {
        releaseRecorder()
    }

    /** Stops recording and returns (filePath, durationSeconds). */
    fun stopRecording(): Pair<String, Int>? {
        val file = currentFile
        val elapsedSec = (((System.currentTimeMillis() - startTimeMs) / 1000L).toInt()).coerceAtLeast(1)
        val wasRecording = isRecording
        if (wasRecording) {
            runCatching { recorder?.stop() }
        }
        releaseRecorder()
        return if (wasRecording && file != null && file.exists() && file.length() > 0L) {
            file.absolutePath to elapsedSec
        } else {
            null
        }
    }

    fun cancelRecording() {
        val file = currentFile
        if (isRecording) {
            runCatching { recorder?.stop() }
        }
        releaseRecorder()
        runCatching { file?.delete() }
    }

    private fun releaseRecorder() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
        isRecording = false
    }

    fun play(path: String, onComplete: () -> Unit): Result<Unit> = runCatching {
        stopPlayback()
        val mp = MediaPlayer().apply {
            setDataSource(path)
            setOnCompletionListener {
                stopPlayback()
                onComplete()
            }
            setOnErrorListener { _, _, _ ->
                stopPlayback()
                onComplete()
                true
            }
            prepare()
            start()
        }
        player = mp
    }.onFailure {
        stopPlayback()
        onComplete()
    }

    fun stopPlayback() {
        runCatching {
            player?.let {
                if (it.isPlaying) it.stop()
                it.reset()
                it.release()
            }
        }
        player = null
    }

    fun release() {
        cancelRecording()
        stopPlayback()
    }
}
