package com.tank2.projector.ui

import android.widget.SeekBar

abstract class OnStopSeekListener : SeekBar.OnSeekBarChangeListener {
    abstract fun onStopTracking(seekBar: SeekBar, progress: Int)

    override fun onStartTrackingTouch(seekBar: SeekBar) {}

    override fun onStopTrackingTouch(seekBar: SeekBar) {
        onStopTracking(seekBar, seekBar.progress)
    }
}
