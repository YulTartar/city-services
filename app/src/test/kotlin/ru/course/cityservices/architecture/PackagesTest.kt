package ru.course.cityservices.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertTrue
import org.junit.Test

class PackagesTest {
    @Test
    fun domainDoesNotDependOnAndroid() {
        val files = Konsist.scopeFromProduction().files.filter {
            it.packagee?.name == "ru.course.cityservices.domain"
        }
        assertTrue("Не найдены файлы domain", files.isNotEmpty())
        val forbidden = files.flatMap { it.imports }.map { it.name }
            .filter { it.startsWith("android.") || it.startsWith("androidx.") }
        assertTrue(forbidden.toString(), forbidden.isEmpty())
    }
}
