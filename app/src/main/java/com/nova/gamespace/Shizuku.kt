package com.nova.gamespace

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import rikka.shizuku.Shizuku

enum class SState { NOT_INSTALLED, NOT_RUNNING, NEED_PERMISSION, READY }

object Gate {
    const val PKG = "moe.shizuku.privileged.api"
    private const val REQ = 4321
    var state by mutableStateOf(SState.NOT_RUNNING)
        private set
    var uid by mutableStateOf(-1)
        private set

    fun refresh(ctx: Context) {
        state = try {
            when {
                !Shizuku.pingBinder() -> if (installed(ctx)) SState.NOT_RUNNING else SState.NOT_INSTALLED
                Shizuku.isPreV11() -> SState.NOT_RUNNING
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> SState.READY
                else -> SState.NEED_PERMISSION
            }
        } catch (t: Throwable) {
            SState.NOT_RUNNING
        }
        uid = if (state == SState.READY) runCatching { Shizuku.getUid() }.getOrDefault(-1) else -1
    }

    fun request() {
        runCatching { Shizuku.requestPermission(REQ) }
    }

    private fun installed(ctx: Context) =
        runCatching { ctx.packageManager.getPackageInfo(PKG, 0); true }.getOrDefault(false)
}

/** Menjalankan perintah shell lewat Shizuku (uid shell/root). */
object Sh {
    data class Res(val ok: Boolean, val out: String)

    private val newProcess by lazy {
        Shizuku::class.java.getDeclaredMethod(
            "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
        ).also { it.isAccessible = true }
    }

    fun run(cmd: String): Res = try {
        val p = newProcess.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
        var err = ""
        val t = Thread { err = runCatching { p.errorStream.bufferedReader().readText() }.getOrDefault("") }
        t.start()
        val out = p.inputStream.bufferedReader().readText()
        val code = p.waitFor()
        t.join(1000)
        Res(code == 0, out.ifBlank { err }.trim())
    } catch (e: Throwable) {
        Res(false, e.cause?.message ?: e.message ?: "error")
    }
}
