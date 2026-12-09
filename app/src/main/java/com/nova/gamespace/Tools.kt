package com.nova.gamespace

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Screenshot & rekam layar lewat shell Shizuku. */
object Tools {
    var recording by mutableStateOf(false)
    private const val SHOTS = "/sdcard/Pictures/GameSpace"
    private const val VIDS = "/sdcard/Movies/GameSpace"

    fun screenshot(): Sh.Res {
        val f = "$SHOTS/GS_${System.currentTimeMillis()}.png"
        val r = Sh.run("mkdir -p $SHOTS; screencap -p $f")
        if (r.ok) Sh.run("am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file://$f")
        return Sh.Res(r.ok, f)
    }

    fun syncRec() { recording = Sh.run("pidof screenrecord").ok }

    fun toggleRec(): Boolean {
        syncRec()
        if (recording) {
            Sh.run("pkill -2 screenrecord")
            recording = false
        } else {
            Sh.run("mkdir -p $VIDS; nohup screenrecord --bit-rate 8000000 --time-limit 180 $VIDS/GS_${System.currentTimeMillis()}.mp4 >/dev/null 2>&1 &")
            recording = true
        }
        return recording
    }
}
