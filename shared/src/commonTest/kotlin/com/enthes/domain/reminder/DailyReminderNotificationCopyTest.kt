package com.enthes.domain.reminder

import com.enthes.domain.model.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class DailyReminderNotificationCopyTest {

    private val forbiddenClinicalTerms = listOf(
        "arthritis",
        "artritis",
        "spondylo",
        "espondilo",
        "pain",
        "dolor",
        "flare",
        "brote",
        "stiffness",
        "rigidez",
        "fatigue",
        "fatiga",
        "disease",
        "enfermedad",
        "symptom",
        "síntoma",
    )

    @Test
    fun resolvesExplicitEnglishAndSpanishCopy() {
        val english = resolveDailyReminderNotificationCopy(
            language = AppLanguage.ENGLISH,
            systemLanguageTag = "es-ES",
        )
        assertEquals("Enthes", english.title)
        assertEquals("Time for your daily check-in", english.body)

        val spanish = resolveDailyReminderNotificationCopy(
            language = AppLanguage.SPANISH,
            systemLanguageTag = "en-US",
        )
        assertEquals("Enthes", spanish.title)
        assertEquals("Hora de tu registro diario", spanish.body)
    }

    @Test
    fun resolvesSystemLanguageFallback() {
        val spanishSystem = resolveDailyReminderNotificationCopy(
            language = AppLanguage.SYSTEM,
            systemLanguageTag = "es-ES",
        )
        assertEquals("Hora de tu registro diario", spanishSystem.body)

        val frenchSystem = resolveDailyReminderNotificationCopy(
            language = AppLanguage.SYSTEM,
            systemLanguageTag = "fr-FR",
        )
        assertEquals("Time for your daily check-in", frenchSystem.body)
    }

    @Test
    fun notificationCopyContainsZeroSensitiveClinicalDetails() {
        val allCopies = listOf(
            resolveDailyReminderNotificationCopy(AppLanguage.ENGLISH, "en"),
            resolveDailyReminderNotificationCopy(AppLanguage.SPANISH, "es"),
        )

        allCopies.forEach { copy ->
            val combined = listOf(
                copy.title,
                copy.body,
                copy.channelName,
                copy.channelDescription,
            ).joinToString(" ").lowercase()

            forbiddenClinicalTerms.forEach { term ->
                assertFalse(
                    actual = combined.contains(term),
                    message = "Notification copy must not contain sensitive clinical term '$term'",
                )
            }
        }
    }
}
