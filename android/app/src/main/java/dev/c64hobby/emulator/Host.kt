package dev.c64hobby.emulator

import android.view.Surface

/** The native side (host.cpp). One core per process. */
object Host {
    init { System.loadLibrary("host") }

    external fun start(library: String, systemDir: String, saveDir: String, content: String?): Boolean
    external fun stop()
    external fun setPaused(value: Boolean)
    external fun setSurface(surface: Surface?)
    external fun key(code: Int, down: Boolean)
    external fun matrixKey(row: Int, col: Int, down: Boolean)
    external fun reset()
    /** [buttons] is a bit mask of [Pad] values, the sticks go from -32767 to 32767. */
    external fun setPad(buttons: Int, lx: Int, ly: Int, rx: Int, ry: Int)
    external fun setFastForward(value: Boolean)
    external fun isFastForward(): Boolean
    external fun setOption(key: String, value: String)
    external fun options(): Array<String>
    external fun saveState(path: String): Boolean
    external fun loadState(path: String): Boolean
    external fun diskCount(): Int
    external fun diskIndex(): Int
    external fun diskLabel(index: Int): String
    external fun insertDisk(index: Int): Boolean
    external fun takeMessage(): String?
    external fun aspect(): Float
    external fun isRunning(): Boolean
}
