package com.sosauce.cinnamon.features.incall.recording

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.sosauce.cinnamon.R
import com.sosauce.cinnamon.features.incall.InCallRepository
import com.sosauce.cinnamon.features.incall.InCallState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * @param isRecording a recording is running
 * @param startedAtMillis wall clock start, for the elapsed time shown by the call screen
 */
data class CallRecordingState(
    val isRecording: Boolean = false,
    val startedAtMillis: Long = 0L
)

/**
 * Records the ongoing call into an .m4a file.
 *
 * **What Android allows.** Recording both sides of a cellular call needs the `VOICE_CALL` audio
 * source, which Android (10+) only opens for apps holding the system-only
 * `CAPTURE_AUDIO_OUTPUT` permission, even for the default dialer. So the recorder tries
 * `VOICE_CALL` first (system / rooted installs, some ROMs) and falls back to the microphone. With
 * the microphone, the other person is only heard when the call is on the speaker; on some devices
 * Android silences the microphone completely during calls, which is detected (see [watchSilence])
 * and reported to the user instead of silently producing an empty file.
 *
 * **Where files go.** Android 10+: `Recordings/Cinnamon` (Android 12+) or `Music/Cinnamon`
 * through MediaStore, visible in file managers and players, no storage permission needed.
 * Android 8–9: the app's own external folder (`Android/data/<package>/files/Music/Cinnamon`).
 *
 * The recording stops by itself when the call ends ([InCallState] leaves `Active`).
 */
class CallRecorder(
    private val context: Context,
    private val inCallRepository: InCallRepository,
    private val scope: CoroutineScope
) {

    private val _state = MutableStateFlow(CallRecordingState())
    val state: StateFlow<CallRecordingState> = _state.asStateFlow()

    private var recorder: MediaRecorder? = null
    private var output: RecordingOutput? = null
    private var silenceJob: Job? = null

    init {
        scope.launch {
            inCallRepository.inCallState
                .distinctUntilChangedBy { it is InCallState.Active }
                .collect { state ->
                    if (state !is InCallState.Active && _state.value.isRecording) stop()
                }
        }
    }

    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    fun toggle(callerName: String?) {
        if (_state.value.isRecording) stop() else start(callerName)
    }

    /**
     * @param callerName name or number of the other person, used in the file name
     */
    fun start(callerName: String?) {
        if (_state.value.isRecording) return
        if (!hasPermission()) {
            toast(R.string.call_recording_permission)
            return
        }

        val newOutput = try {
            createOutput(callerName)
        } catch (_: Exception) {
            null
        }
        if (newOutput == null) {
            toast(R.string.call_recording_failed)
            return
        }

        val mediaRecorder = AUDIO_SOURCES.firstNotNullOfOrNull { source -> tryStart(source, newOutput) }
        if (mediaRecorder == null) {
            newOutput.discard(context)
            toast(R.string.call_recording_failed)
            return
        }

        recorder = mediaRecorder
        output = newOutput
        _state.value = CallRecordingState(
            isRecording = true,
            startedAtMillis = System.currentTimeMillis()
        )
        toast(R.string.call_recording_started)
        // some ROMs "open" VOICE_CALL but feed silence, so every source is watched
        watchSilence(mediaRecorder)
    }

    fun stop() {
        silenceJob?.cancel()
        silenceJob = null
        val mediaRecorder = recorder ?: return
        val finishedOutput = output
        recorder = null
        output = null
        _state.value = CallRecordingState()

        val stoppedCleanly = try {
            mediaRecorder.stop()
            true
        } catch (_: RuntimeException) {
            // stop() throws when nothing was captured, the file is unusable then
            false
        } finally {
            mediaRecorder.release()
        }

        if (finishedOutput == null) return
        if (stoppedCleanly) {
            finishedOutput.publish(context)
            toast(R.string.call_recording_saved, finishedOutput.displayLocation)
        } else {
            finishedOutput.discard(context)
            toast(R.string.call_recording_failed)
        }
    }

    private fun tryStart(source: Int, target: RecordingOutput): MediaRecorder? {
        val mediaRecorder = newMediaRecorder()
        return try {
            mediaRecorder.setAudioSource(source)
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mediaRecorder.setAudioChannels(1)
            mediaRecorder.setAudioSamplingRate(44_100)
            mediaRecorder.setAudioEncodingBitRate(96_000)
            target.attachTo(mediaRecorder)
            mediaRecorder.prepare()
            mediaRecorder.start()
            mediaRecorder
        } catch (_: Exception) {
            // VOICE_CALL without CAPTURE_AUDIO_OUTPUT fails here (setAudioSource / start)
            mediaRecorder.release()
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun newMediaRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()

    /**
     * When Android mutes the microphone for the duration of the call, the amplitude stays at 0:
     * tell the user once instead of letting them find an empty file after the call.
     */
    private fun watchSilence(mediaRecorder: MediaRecorder) {
        silenceJob?.cancel()
        silenceJob = scope.launch {
            // the first value of getMaxAmplitude() is always 0, read it once to reset it
            runCatching { mediaRecorder.maxAmplitude }
            var silentSamples = 0
            repeat(SILENCE_SAMPLES) {
                delay(SILENCE_SAMPLE_MILLIS)
                if (recorder !== mediaRecorder) return@launch
                val amplitude = runCatching { mediaRecorder.maxAmplitude }.getOrDefault(0)
                if (amplitude == 0) silentSamples++ else return@launch
            }
            if (silentSamples == SILENCE_SAMPLES) toast(R.string.call_recording_silent, long = true)
        }
    }

    private fun createOutput(callerName: String?): RecordingOutput {
        val time = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
        val who = callerName
            ?.replace(INVALID_FILE_CHARS, "_")
            ?.trim()
            ?.take(40)
            ?.takeIf { it.isNotBlank() }
            ?: "call"
        val fileName = "${who}_$time.m4a"

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relativePath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                "${Environment.DIRECTORY_RECORDINGS}/$FOLDER_NAME"
            } else {
                "${Environment.DIRECTORY_MUSIC}/$FOLDER_NAME"
            }
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                put(MediaStore.Audio.Media.RELATIVE_PATH, relativePath)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val uri = requireNotNull(context.contentResolver.insert(collection, values))
            val descriptor = context.contentResolver.openFileDescriptor(uri, "rw")
            if (descriptor == null) {
                context.contentResolver.delete(uri, null, null)
                error("no file descriptor")
            }
            RecordingOutput.Media(uri, descriptor, "$relativePath/$fileName")
        } else {
            val folder = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), FOLDER_NAME)
            folder.mkdirs()
            val file = File(folder, fileName)
            RecordingOutput.Legacy(file, file.absolutePath)
        }
    }

    private fun toast(message: Int, vararg args: Any, long: Boolean = false) {
        scope.launch(Dispatchers.Main) {
            Toast.makeText(
                context,
                context.getString(message, *args),
                if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
            ).show()
        }
    }

    private sealed interface RecordingOutput {
        val displayLocation: String
        fun attachTo(recorder: MediaRecorder)
        fun publish(context: Context)
        fun discard(context: Context)

        /** MediaStore item, pending (hidden) until the recording is finished. */
        class Media(
            val uri: Uri,
            val descriptor: ParcelFileDescriptor,
            override val displayLocation: String
        ) : RecordingOutput {
            override fun attachTo(recorder: MediaRecorder) =
                recorder.setOutputFile(descriptor.fileDescriptor)

            override fun publish(context: Context) {
                runCatching { descriptor.close() }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runCatching {
                        context.contentResolver.update(
                            uri,
                            ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) },
                            null,
                            null
                        )
                    }
                }
            }

            override fun discard(context: Context) {
                runCatching { descriptor.close() }
                runCatching { context.contentResolver.delete(uri, null, null) }
            }
        }

        /** Android 8–9: plain file in the app's external folder. */
        class Legacy(
            val file: File,
            override val displayLocation: String
        ) : RecordingOutput {
            override fun attachTo(recorder: MediaRecorder) = recorder.setOutputFile(file.absolutePath)
            override fun publish(context: Context) = Unit
            override fun discard(context: Context) {
                runCatching { file.delete() }
            }
        }
    }

    private companion object {
        const val FOLDER_NAME = "Cinnamon"

        /** Both sides when allowed (system / root), then the microphone. */
        val AUDIO_SOURCES = listOf(
            MediaRecorder.AudioSource.VOICE_CALL,
            MediaRecorder.AudioSource.MIC
        )

        const val SILENCE_SAMPLES = 4
        const val SILENCE_SAMPLE_MILLIS = 1_000L

        val INVALID_FILE_CHARS = Regex("[\\\\/:*?\"<>|\\s]+")
    }
}
