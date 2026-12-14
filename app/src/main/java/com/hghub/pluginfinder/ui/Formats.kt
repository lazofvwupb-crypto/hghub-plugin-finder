package com.hghub.pluginfinder.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 小工具：时间显示、天序号。 */
object Formats {

    fun clock(ts: Long): String {
        if (ts <= 0L) return "--:--"
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))
    }

    /** 「编辑精选」按天轮换用的天序号（UTC 天）。 */
    fun dayIndex(now: Long = System.currentTimeMillis()): Long = now / 86_400_000L
}
