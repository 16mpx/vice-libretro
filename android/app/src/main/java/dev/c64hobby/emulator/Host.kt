package dev.c64hobby.emulator

import android.view.Surface

/** The native side (host.cpp). One core per process. */
object Host {
    init { System.loadLibrary("host") }

    external fun start(library: String, systemDir: String, saveDir: String): Boolean
    external fun stop()
    external fun setPaused(value: Boolean)
    external fun setSurface(surface: Surface?)
    external fun key(code: Int, down: Boolean)
    external fun reset()
    external fun aspect(): Float
    external fun isRunning(): Boolean
}
