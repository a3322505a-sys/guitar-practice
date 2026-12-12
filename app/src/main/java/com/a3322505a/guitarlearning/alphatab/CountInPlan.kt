package com.a3322505a.guitarlearning.alphatab

import android.content.SharedPreferences
import com.a3322505a.guitarlearning.music.score.Meter
import com.a3322505a.guitarlearning.music.score.Q
import com.a3322505a.guitarlearning.practice.compile.PerformancePlan

/** 预备拍模式：4 拍（整小节）、2 拍（半小节）、0 拍无缝（无预备拍且循环首尾无缝连播）。 */
enum class CountInMode(
    val prefValue: String,
    val label: String,
    val shortLabel: String,
    val optionLabel: String,
) {
    FOUR_BEATS("4", "4 拍", "预备4拍", "4 拍"),
    TWO_BEATS("2", "2 拍", "预备2拍", "2 拍"),
    NONE("0", "0 拍 · 无缝", "0拍无缝", "0 拍无缝");

    val hasCountIn: Boolean get() = this != NONE

    fun toggled(): CountInMode = when (this) {
        FOUR_BEATS -> TWO_BEATS
        TWO_BEATS -> NONE
        NONE -> FOUR_BEATS
    }

    fun save(prefs: SharedPreferences) {
        prefs.edit().putString(PREF_KEY, prefValue).apply()
    }

    companion object {
        const val PREF_KEY = "count-in-mode"
        val DEFAULT = FOUR_BEATS

        fun fromPref(value: String?): CountInMode = when (value) {
            TWO_BEATS.prefValue -> TWO_BEATS
            NONE.prefValue -> NONE
            else -> FOUR_BEATS
        }

        fun load(prefs: SharedPreferences): CountInMode =
            fromPref(prefs.getString(PREF_KEY, DEFAULT.prefValue))
    }
}

/** 单个预备拍点的语义描述，供方案 A 视觉提示纯只读渲染。 */
data class CountInBeat(
    val index: Int,
    val displayNumber: Int,
    val barIndex: Int,
    val totalBars: Int,
    val barSize: Int,
    val isAccent: Boolean,
    val isLeadIn: Boolean,
    val isFinalBeat: Boolean,
)

data class CountInPlan(
    val meter: Meter,
    val leadInBeats: Int,
    val entrySlotInBar: Int,
    val beats: List<CountInBeat>,
    val mode: CountInMode = CountInMode.DEFAULT,
) {
    val totalClicks: Int get() = beats.size
    val groupStarts: Set<Int> get() = groupStartIndices(meter)

    companion object {
        /** 计算每个强拍/拍组首拍在 1..numerator 中的位置。 */
        fun groupStartIndices(meter: Meter): Set<Int> {
            val groups = meter.beatGroups
                .takeIf { it.isNotEmpty() && it.sum() == meter.numerator && it.any { g -> g > 1 } }
                ?: defaultGroups(meter.numerator, meter.denominator)
            val result = mutableSetOf<Int>()
            var pos = 1
            for (g in groups) {
                result += pos
                pos += g
            }
            return result
        }

        private fun defaultGroups(numerator: Int, denominator: Int): List<Int> = when {
            denominator == 8 && numerator % 3 == 0 && numerator >= 6 -> List(numerator / 3) { 3 }
            else -> listOf(numerator.coerceAtLeast(1))
        }

        /** 从编译结果的首个访问小节提取真实弱起前置拍长（四分音符为单位）。 */
        fun leadInForFirstVisit(plan: PerformancePlan): Q {
            val v0 = plan.visits.firstOrNull() ?: return Q.ZERO
            if (v0.duration >= v0.measure.meter.duration) return Q.ZERO
            val explicit = v0.measure.leadIn + (plan.score.measureIndices[v0.measure.id]?.let {
                v0.sourceStart - plan.score.measureStarts[it]
            } ?: Q.ZERO)
            return if (explicit > Q.ZERO) explicit else (v0.measure.meter.duration - v0.duration)
        }

        /** 仅当弱起前空缺恰好为分母拍的整数倍且小于一整小节时返回 >0，避免分数拍破坏节拍网格。 */
        fun exactLeadInBeats(meter: Meter, leadInQuarters: Q): Int {
            if (leadInQuarters <= Q.ZERO) return 0
            val inDenominatorUnits = leadInQuarters * Q(meter.denominator.toLong(), 4L)
            if (inDenominatorUnits.d != 1L) return 0
            val count = inDenominatorUnits.n.toInt()
            return if (count in 1 until meter.numerator) count else 0
        }

        /** 极短分母拍号（如 9/32、7/16，分母 >= 16）不适合按分母逐拍打点，自动折算为 4/4 四分拍。 */
        fun effectiveMeter(meter: Meter): Meter =
            if (meter.denominator >= 16) Meter(4, 4, listOf(1, 1, 1, 1)) else meter

        /** 计算某小节作为起播点时，MIDI TimeSignatureEvent 应写入的预备拍总声数。 */
        fun midiNumeratorFor(
            meter: Meter,
            leadInQuarters: Q = Q.ZERO,
            mode: CountInMode = CountInMode.DEFAULT,
        ): Int {
            val eff = effectiveMeter(meter)
            if (mode == CountInMode.NONE) return eff.numerator.coerceAtLeast(1)
            val baseClicks = when (mode) {
                CountInMode.TWO_BEATS -> 2
                CountInMode.FOUR_BEATS -> {
                    val baseBars = if (eff.numerator <= 2) 2 else 1
                    eff.numerator.coerceAtLeast(1) * baseBars
                }
                CountInMode.NONE -> eff.numerator.coerceAtLeast(1)
            }
            val leadInBeats = if (eff == meter) exactLeadInBeats(meter, leadInQuarters) else 0
            return baseClicks + leadInBeats
        }

        fun forMeter(
            meter: Meter,
            leadInQuarters: Q = Q.ZERO,
            mode: CountInMode = CountInMode.DEFAULT,
        ): CountInPlan {
            val eff = effectiveMeter(meter)
            if (mode == CountInMode.NONE) {
                return CountInPlan(
                    meter = eff,
                    leadInBeats = 0,
                    entrySlotInBar = 1,
                    beats = emptyList(),
                    mode = mode,
                )
            }
            val n = eff.numerator.coerceAtLeast(1)
            val leadIn = if (eff == meter) exactLeadInBeats(meter, leadInQuarters) else 0
            val accents = groupStartIndices(eff)
            val raw = mutableListOf<CountInBeat>()
            var idx = 1
            val baseBars = when (mode) {
                CountInMode.TWO_BEATS -> 1
                CountInMode.FOUR_BEATS -> if (n <= 2) 2 else 1
                CountInMode.NONE -> 0
            }
            val totalBars = baseBars + if (leadIn > 0) 1 else 0
            if (mode == CountInMode.TWO_BEATS) {
                for (slot in 1..2) {
                    raw += CountInBeat(
                        index = idx++,
                        displayNumber = slot,
                        barIndex = 0,
                        totalBars = totalBars,
                        barSize = 2,
                        isAccent = slot == 1,
                        isLeadIn = false,
                        isFinalBeat = false,
                    )
                }
            } else {
                repeat(baseBars) { b ->
                    for (slot in 1..n) {
                        raw += CountInBeat(
                            index = idx++,
                            displayNumber = slot,
                            barIndex = b,
                            totalBars = totalBars,
                            barSize = n,
                            isAccent = slot in accents,
                            isLeadIn = false,
                            isFinalBeat = false,
                        )
                    }
                }
            }
            if (leadIn > 0) {
                for (slot in 1..leadIn) {
                    raw += CountInBeat(
                        index = idx++,
                        displayNumber = slot,
                        barIndex = baseBars,
                        totalBars = totalBars,
                        barSize = n,
                        isAccent = slot in accents,
                        isLeadIn = true,
                        isFinalBeat = false,
                    )
                }
            }
            val finalBeats = raw.mapIndexed { i, b -> b.copy(isFinalBeat = i == raw.lastIndex) }
            return CountInPlan(
                meter = eff,
                leadInBeats = leadIn,
                entrySlotInBar = if (leadIn > 0) leadIn + 1 else 1,
                beats = finalBeats,
                mode = mode,
            )
        }
    }
}
