package com.pluck.app.engine

import java.time.Instant
import java.time.ZoneId

/** Local midnight (ms) for the day containing [nowMillis] — the daily-limit boundary (spec §5). */
fun startOfLocalDay(nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
    Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
