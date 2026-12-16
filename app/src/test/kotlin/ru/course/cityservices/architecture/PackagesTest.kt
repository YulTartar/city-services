package ru.course.cityservices.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertTrue
import org.junit.Test

class PackagesTest {
    @Test
    fun domainAndModelsDoNotDependOnAndroid() {
        val files = Konsist.scopeFromProduction().files.filter {
            it.packagee?.name in setOf("ru.course.cityservices.domain", "ru.course.cityservices.model")
        }
        assertTrue("Не найдены domain и model", files.map { it.packagee?.name }.distinct().size == 2)
        val forbidden = files.flatMap { it.imports }.map { it.name }
            .filter { it.startsWith("android.") || it.startsWith("androidx.") }
        assertTrue(forbidden.toString(), forbidden.isEmpty())
    }
}
