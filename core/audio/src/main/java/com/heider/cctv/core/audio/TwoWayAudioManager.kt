package com.heider.cctv.core.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Captura de micrófono en tiempo real (PCM 8kHz -> G.711 u-law) para cámaras
 * compatibles con canal de retorno de audio ONVIF Profile T.
 */
class TwoWayAudioManager {
    private var recordJob: Job? = null
    private var audioRecord: AudioRecord? = null

    @SuppressLint("MissingPermission")
    fun startTalk(
        scope: CoroutineScope,
        onEncodedChunk: (ByteArray) -> Unit,
        onError: (String) -> Unit
    ) {
        stopTalk()
        val sampleRate = 8000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            onError("No se pudo inicializar el micrófono del teléfono.")
            return
        }

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 2
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            onError("Permiso de micrófono no concedido o dispositivo ocupado.")
            recorder.release()
            return
        }

        audioRecord = recorder
        recorder.startRecording()

        recordJob = scope.launch(Dispatchers.IO) {
            val pcmBuffer = ShortArray(minBuf / 2)
            while (isActive) {
                val read = recorder.read(pcmBuffer, 0, pcmBuffer.size)
                if (read > 0) {
                    val ulaw = ByteArray(read) { i -> linearToUlaw(pcmBuffer[i]) }
                    onEncodedChunk(ulaw)
                }
            }
        }
    }

    fun stopTalk() {
        recordJob?.cancel()
        recordJob = null
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
    }

    private fun linearToUlaw(sample: Short): Byte {
        var pcm = sample.toInt()
        val sign = if (pcm < 0) {
            pcm = -pcm
            0x80
        } else {
            0
        }
        if (pcm > 32635) pcm = 32635
        pcm += 0x84
        var exponent = 7
        var expMask = 0x4000
        while (exponent > 0 && (pcm and expMask) == 0) {
            exponent--
            expMask = expMask shr 1
        }
        val mantissa = (pcm shr (exponent + 3)) and 0x0F
        return (sign or (exponent shl 4) or mantissa).inv().toByte()
    }
}
