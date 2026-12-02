package com.palestine.tvlauncher.network

/**
 * NetGate — بوابة الشبكة للتحكم في الجلب وفق منهجية UrTV.
 *
 * - allowed: هل يُسمح بالجلب أصلاً؟ (عندما تكون الواجهة الرئيسية أمام المستخدم أو الشاشة مضاءة)
 * - due: هل حان وقت الجلب؟ (مراعاة الحد الأدنى بين الجلبتين minGapMs)
 * - backgroundOk: هل يُسمح بالجلب في الخلفية؟ (فقط عندما تكون الشاشة مضاءة)
 */
object NetGate {

    /**
     * يُسمح بالجلب فقط عندما تكون الواجهة الرئيسية أمام المستخدم أو الشاشة مضاءة.
     * ملاحظة: نستخدم AND (وليس OR) حتى لا نجلب والشاشة مطفأة.
     */
    fun allowed(homeInFront: Boolean, displayOn: Boolean): Boolean = homeInFront && displayOn

    fun backgroundOk(displayOn: Boolean): Boolean = displayOn

    fun due(
        homeInFront: Boolean,
        displayOn: Boolean,
        lastFetchAt: Long,
        minGapMs: Long,
        now: Long
    ): Boolean {
        // السماح بأول تشغيل: لم يسبق الجلب (lastFetchAt == 0) أو تغيّرت ساعة الجهاز للأمام (lastFetchAt > now)
        if (lastFetchAt <= 0L || lastFetchAt > now) return allowed(homeInFront, displayOn)
        if (!allowed(homeInFront, displayOn)) return false
        if (minGapMs <= 0L) return true
        return now - lastFetchAt >= minGapMs
    }
}