package com.lordstudio.app

import android.app.Activity
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val names = listOf("KICK", "SNARE", "HI-HAT", "CLAP")
    private val pattern = Array(4) { BooleanArray(16) }
    private val cells = Array(4) { arrayOfNulls<Button>(16) }
    private var bpm = 120
    private var step = 0
    private var playing = false
    private val handler = Handler(Looper.getMainLooper())
    private var synth: ToneGenerator? = null
    private lateinit var tempoText: TextView
    private lateinit var statusText: TextView

    private val clock = object : Runnable {
        override fun run() {
            if (!playing) return
            for (r in names.indices) if (pattern[r][step]) hit(r)
            statusText.text = "PLAYING  •  STEP ${step + 1}/16"
            step = (step + 1) % 16
            handler.postDelayed(this, 60000L / bpm / 4)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        synth = ToneGenerator(AudioManager.STREAM_MUSIC, 90)
        pattern[0][0] = true; pattern[0][8] = true
        pattern[1][4] = true; pattern[1][12] = true
        for (i in 0 until 16 step 2) pattern[2][i] = true
        draw()
    }

    private fun draw() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(14, 24, 14, 18)
            setBackgroundColor(0xFF10121A.toInt())
        }
        root.addView(TextView(this).apply {
            text = "LORD STUDIO"
            textSize = 28f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFC857.toInt())
        })
        root.addView(TextView(this).apply {
            text = "BEAT MAKER  •  STEP SEQUENCER"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFFB7BBC8.toInt())
        })
        tempoText = TextView(this).apply {
            text = "TEMPO: $bpm BPM"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 20, 0, 4)
        }
        root.addView(tempoText)
        val tempo = LinearLayout(this).apply { gravity = Gravity.CENTER }
        tempo.addView(button("−") { bpm = (bpm - 5).coerceAtLeast(50); tempoText.text = "TEMPO: $bpm BPM" })
        tempo.addView(button("+") { bpm = (bpm + 5).coerceAtMost(200); tempoText.text = "TEMPO: $bpm BPM" })
        root.addView(tempo)

        val grid = GridLayout(this).apply { columnCount = 17; rowCount = 4 }
        for (r in names.indices) {
            grid.addView(TextView(this).apply {
                text = names[r]; textSize = 10f; gravity = Gravity.CENTER
                setTextColor(0xFFFFFFFF.toInt())
            }, GridLayout.LayoutParams().apply {
                rowSpec = GridLayout.spec(r); columnSpec = GridLayout.spec(0)
                width = 65; height = 54
            })
            for (c in 0 until 16) {
                val b = Button(this).apply {
                    textSize = 11f; isAllCaps = false; setPadding(0,0,0,0)
                    setOnClickListener { pattern[r][c] = !pattern[r][c]; paint(r,c) }
                }
                cells[r][c] = b
                grid.addView(b, GridLayout.LayoutParams().apply {
                    rowSpec = GridLayout.spec(r); columnSpec = GridLayout.spec(c + 1, 1f)
                    width = 0; height = 54; setMargins(1,2,1,2)
                })
                paint(r,c)
            }
        }
        root.addView(grid)
        val actions = LinearLayout(this).apply { gravity = Gravity.CENTER }
        actions.addView(button("▶ PLAY") { start() })
        actions.addView(button("■ STOP") { stop() })
        root.addView(actions)
        statusText = TextView(this).apply {
            text = "READY • TAP STEPS TO MAKE A BEAT"
            gravity = Gravity.CENTER; textSize = 12f
            setTextColor(0xFFB7BBC8.toInt()); setPadding(0,18,0,8)
        }
        root.addView(statusText)
        root.addView(TextView(this).apply {
            text = "Starter edition • More instruments and recording are planned."
            gravity = Gravity.CENTER; textSize = 11f
            setTextColor(0xFF8E94A5.toInt())
        })
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label; isAllCaps = false; setOnClickListener { action() }
    }

    private fun paint(r: Int, c: Int) {
        cells[r][c]?.apply {
            text = if (pattern[r][c]) "●" else "○"
            setBackgroundColor(if (pattern[r][c]) 0xFFFFC857.toInt() else 0xFF303545.toInt())
            setTextColor(if (pattern[r][c]) 0xFF10121A.toInt() else 0xFFE5E7EF.toInt())
        }
    }

    private fun start() {
        if (playing) return
        playing = true; step = 0; handler.post(clock)
    }

    private fun stop() {
        playing = false; handler.removeCallbacks(clock)
        if (::statusText.isInitialized) statusText.text = "STOPPED"
    }

    private fun hit(row: Int) {
        val tone = when (row) {
            0 -> ToneGenerator.TONE_DTMF_0
            1 -> ToneGenerator.TONE_DTMF_5
            2 -> ToneGenerator.TONE_PROP_BEEP
            else -> ToneGenerator.TONE_DTMF_9
        }
        synth?.startTone(tone, 75)
    }

    override fun onDestroy() {
        stop(); synth?.release(); synth = null
        super.onDestroy()
    }
}
