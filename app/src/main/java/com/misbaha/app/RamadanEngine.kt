package com.misbaha.app

import java.time.Duration
import java.time.ZonedDateTime

enum class RamadanMode { AUTO, ON, OFF }

enum class RamadanPhase(val title: String, val hint: String) {
    SUHOOR("وقت السحور", "تسحّر فإن في السحور بركة"),
    IMSAK("قرب الإمساك", "أنهِ سحورك وانوِ الصيام"),
    FASTING("الصيام", "اغتنم يومك بالقرآن والذكر"),
    NEAR_IFTAR("قرب الإفطار", "أكثر من الدعاء"),
    IFTAR("الإفطار", "ذهب الظمأ وابتلّت العروق"),
    TARAWEEH("التراويح", "صلاة العشاء والقيام"),
    NIGHT("الليل", "قيام واستغفار")
}

enum class RamadanStage { BEFORE, DURING, AFTER }

data class RamadanState(val phase: RamadanPhase, val nextLabel: String, val seconds: Long)

/** منطق خالص بلا Android. الإمساك عند الفجر كما في RamadanTimes. */
object RamadanEngine {
    fun active(mode: RamadanMode, today: Int, tomorrow: Int, afterMaghrib: Boolean): Boolean = when (mode) {
        RamadanMode.ON -> true
        RamadanMode.OFF -> false
        RamadanMode.AUTO -> today == 9 || (afterMaghrib && tomorrow == 9)
    }

    /** المعاينة اليدوية تنتهي بانتهاء يومها، والإيقاف بانتهاء شهره؛ ثم يعود الوضع تلقائياً. */
    fun effectiveMode(stored: RamadanMode, savedDay: String?, today: String, savedMonth: String?, month: String) = when {
        stored == RamadanMode.ON && savedDay == today -> RamadanMode.ON
        stored == RamadanMode.OFF && savedMonth == month -> RamadanMode.OFF
        else -> RamadanMode.AUTO
    }

    /** قبل رمضان: استعداد؛ أثناءه: البرنامج؛ شوال: الملخص. */
    fun stage(active: Boolean, month: Int) = when {
        active -> RamadanStage.DURING
        month == 10 -> RamadanStage.AFTER
        else -> RamadanStage.BEFORE
    }

    /** [taraweehTonight] خاطئ ليلة العيد. */
    fun state(
        now: ZonedDateTime, fajr: ZonedDateTime, maghrib: ZonedDateTime, isha: ZonedDateTime,
        nextFajr: ZonedDateTime, taraweehTonight: Boolean = true
    ): RamadanState {
        fun at(p: RamadanPhase, label: String, t: ZonedDateTime) =
            RamadanState(p, label, Duration.between(now, t).seconds.coerceAtLeast(0))
        val target = if (now.isBefore(fajr)) fajr else nextFajr
        return when {
            now.isBefore(fajr.minusMinutes(90)) -> at(RamadanPhase.NIGHT, "الإمساك", fajr)
            now.isBefore(fajr.minusMinutes(10)) -> at(RamadanPhase.SUHOOR, "الإمساك", fajr)
            now.isBefore(fajr) -> at(RamadanPhase.IMSAK, "الإمساك", fajr)
            now.isBefore(maghrib.minusMinutes(45)) -> at(RamadanPhase.FASTING, "الإفطار", maghrib)
            now.isBefore(maghrib) -> at(RamadanPhase.NEAR_IFTAR, "الإفطار", maghrib)
            now.isBefore(isha) -> at(RamadanPhase.IFTAR, "العشاء", isha)
            taraweehTonight && now.isBefore(isha.plusHours(2)) -> at(RamadanPhase.TARAWEEH, "الإمساك", target)
            else -> at(RamadanPhase.NIGHT, "الإمساك", target)
        }
    }

    /** ليلة وترية من العشر الأواخر؛ الليلة تبدأ من المغرب. */
    fun oddLastTenNight(hijriMonth: Int, nightDay: Int) =
        hijriMonth == 9 && nightDay >= 21 && nightDay % 2 == 1
}
