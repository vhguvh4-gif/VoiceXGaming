package com.voicex.gaming

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.os.Process
import android.widget.*
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.content.Context
import android.content.Intent
import android.net.Uri

class MainActivity : Activity() {
    private var engine: VoiceEngine? = null
    private lateinit var status: TextView
    private lateinit var modelStatus: TextView
    private lateinit var modelImportButton: Button
    private lateinit var startButton: Button
    private lateinit var effectSpinner: Spinner
    private lateinit var pitchLabel: TextView
    private lateinit var pitchSeek: SeekBar
    private val effects = listOf("Clean", "Deep", "High", "Robot", "Echo")
    private var pitch = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 12, 25)
        window.navigationBarColor = Color.rgb(8, 12, 25)
        buildUi()
    }

    private fun buildUi() {
        val bg = Color.rgb(8, 12, 25)
        val panel = Color.rgb(19, 27, 48)
        val cyan = Color.rgb(0, 220, 255)
        val white = Color.WHITE

        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 34, 28, 28)
            setBackgroundColor(bg)
        }
        scroll.addView(layout)
        setContentView(scroll)

        val title = TextView(this).apply {
            text = "VOICEX  //  GAMING"
            textSize = 25f
            setTextColor(cyan)
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        layout.addView(title, matchWrap())
        val subtitle = TextView(this).apply {
            text = "REAL-TIME VOICE FX"
            textSize = 12f
            letterSpacing = 0.22f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 28)
        }
        layout.addView(subtitle, matchWrap())

        status = TextView(this).apply {
            text = "●  READY"
            textSize = 14f
            setTextColor(Color.GREEN)
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 18)
            setBackgroundColor(panel)
        }
        layout.addView(status, matchWrap())

        addSection(layout, "VOICE PROFILE", white)
        effectSpinner = Spinner(this)
        effectSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, effects)
        effectSpinner.setPadding(12, 12, 12, 12)
        layout.addView(effectSpinner, matchWrap())

        addSection(layout, "PITCH CONTROL", white)
        pitchLabel = TextView(this).apply {
            text = "Pitch: 1.00x"
            textSize = 15f
            setTextColor(cyan)
        }
        layout.addView(pitchLabel, matchWrap())
        pitchSeek = SeekBar(this).apply {
            max = 100
            progress = 50
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) {
                    pitch = 50 + p
                    pitchLabel.text = "Pitch: %.2fx".format(pitch / 100f)
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        layout.addView(pitchSeek, matchWrap())

        addSection(layout, "BEATRICE MODEL", white)

        modelStatus = TextView(this).apply {
            text = "●  NO MODEL IMPORTED"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(0, 4, 0, 10)
        }
        layout.addView(modelStatus, matchWrap())

        modelImportButton = Button(this).apply {
            text = "IMPORT BEATRICE MODEL"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                startActivityForResult(intent, 78)
            }
        }
        layout.addView(modelImportButton, matchWrap())

        addSection(layout, "LIVE MONITOR", white)
        val hint = TextView(this).apply {
            text = "Use headphones to reduce feedback. Start monitoring to hear the processed microphone audio."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(0, 4, 0, 18)
        }
        layout.addView(hint, matchWrap())

        startButton = Button(this).apply {
            text = "▶  START LIVE"
            setTextColor(bg)
            setBackgroundColor(cyan)
            textSize = 16f
            setOnClickListener { toggleEngine() }
        }
        layout.addView(startButton, LinearLayout.LayoutParams(-1, 58).apply { topMargin = 14 })

        val note = TextView(this).apply {
            text = "\nIMPORTANT\nThis starter version processes microphone audio and plays it back to headphones/speaker. Android does not normally let one app replace the microphone input used by Free Fire, Discord, or other apps. In-game voice routing is not provided by this prototype."
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(4, 22, 4, 8)
        }
        layout.addView(note, matchWrap())
    }

    private fun addSection(parent: LinearLayout, label: String, color: Int) {
        val t = TextView(this).apply {
            text = label
            textSize = 13f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(color)
            setPadding(2, 26, 0, 10)
        }
        parent.addView(t, matchWrap())
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun toggleEngine() {
        if (engine != null) {
            engine?.stop()
            engine = null
            startButton.text = "▶  START LIVE"
            status.text = "●  READY"
            status.setTextColor(Color.GREEN)
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 77)
            return
        }
        try {
            engine = VoiceEngine(this, { pitch / 100f }, { effectSpinner.selectedItemPosition })
            engine?.start()
            startButton.text = "■  STOP LIVE"
            status.text = "●  LIVE PROCESSING"
            status.setTextColor(Color.rgb(0, 220, 255))
        } catch (e: Exception) {
            status.text = "AUDIO ERROR: ${e.message ?: "unavailable"}"
            status.setTextColor(Color.RED)
            engine = null
        }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode != 78) return

        if (resultCode != Activity.RESULT_OK) {
            modelStatus.text = "●  IMPORT CANCELLED"
            return
        }

        val treeUri = data?.data
        if (treeUri == null) {
            modelStatus.text = "IMPORT FAILED: NO FOLDER"
            return
        }

        modelStatus.text = "●  IMPORTING MODEL..."
        modelImportButton.isEnabled = false

        Thread {
            try {
                val directory = ModelStorage.importModel(this, treeUri)
                runOnUiThread {
                    modelStatus.text = "●  MODEL IMPORTED: ${directory.name}"
                    modelStatus.setTextColor(Color.GREEN)
                    modelImportButton.isEnabled = true
                }
            } catch (e: Exception) {
                runOnUiThread {
                    modelStatus.text =
                        "IMPORT FAILED: ${e.message ?: "UNKNOWN ERROR"}"
                    modelStatus.setTextColor(Color.RED)
                    modelImportButton.isEnabled = true
                }
            }
        }.start()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 77 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            toggleEngine()
        } else {
            status.text = "MICROPHONE PERMISSION REQUIRED"
            status.setTextColor(Color.RED)
        }
    }

    override fun onDestroy() {
        engine?.stop()
        engine = null
        super.onDestroy()
    }
}

private class VoiceEngine(
    private val context: Context,
    private val pitchProvider: () -> Float,
    private val effectProvider: () -> Int
) {
    @Volatile private var running = false
    private var recorder: AudioRecord? = null
    private var track: AudioTrack? = null
    private var worker: Thread? = null
    private val sampleRate = 44100
    private val frameSize = 1024

    fun start() {
        val minIn = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val minOut = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        require(minIn > 0 && minOut > 0) { "audio format unsupported" }

        recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION, sampleRate,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minIn, frameSize * 4)
        )
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        track = AudioTrack(attrs, format, maxOf(minOut, frameSize * 4),
            AudioTrack.MODE_STREAM, AudioManager.AUDIO_SESSION_ID_GENERATE)

        recorder?.startRecording()
        track?.play()
        running = true
        worker = Thread { audioLoop() }.apply { name = "VoiceX-Audio"; start() }
    }

    private fun audioLoop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val input = ShortArray(frameSize)
        val output = ShortArray(frameSize)
        var echoState = 0f
        while (running) {
            val count = recorder?.read(input, 0, input.size) ?: break
            if (count <= 0) continue
            val mode = effectProvider()
            val rate = when (mode) {
                1 -> 0.78f
                2 -> 1.28f
                else -> pitchProvider().coerceIn(0.5f, 1.5f)
            }
            for (i in 0 until count) {
                val sourceIndex = (i * rate).toInt().coerceIn(0, count - 1)
                var x = input[sourceIndex].toFloat()
                when (mode) {
                    3 -> { // Simple robot ring modulation
                        val carrier = if ((i / 5) % 2 == 0) 1f else -1f
                        x *= carrier
                    }
                    4 -> { // Lightweight echo
                        val y = x + echoState * 0.42f
                        echoState = x
                        x = y
                    }
                }
                output[i] = x.coerceIn(-32768f, 32767f).toInt().toShort()
            }
            track?.write(output, 0, count)
        }
    }

    fun stop() {
        running = false
        try { worker?.join(400) } catch (_: InterruptedException) {}
        try { recorder?.stop() } catch (_: Exception) {}
        try { track?.pause(); track?.flush(); track?.stop() } catch (_: Exception) {}
        recorder?.release()
        track?.release()
        recorder = null
        track = null
        worker = null
    }
}
