package eu.clearautomate.app.core.plan

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** Android stores all-day events from midnight to midnight UTC; this is the same midnight in [zone]. Epoch millis. */
fun allDayToLocal(utcMidnight: Long, zone: ZoneId): Long =
    Instant.ofEpochMilli(utcMidnight).atOffset(ZoneOffset.UTC).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
