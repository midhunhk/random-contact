package com.ae.apps.randomcontact

import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.pow

/** The theme colours that are used together must differ by at least 4.5:1, the WCAG AA level for text. */
class ThemeContrastTest {

    private companion object {
        const val MINIMUM = 4.5
        // Unit tests run with the module directory as the working directory
        val RES = File("src/main/res")
    }

    private val colors = items("values/colors.xml", "color")

    @Test
    fun lightTheme() = assertReadable(items("values/themes.xml", "item"))

    @Test
    fun darkTheme() = assertReadable(items("values-night/themes.xml", "item"))

    private fun assertReadable(theme: Map<String, String>) {
        val pairs = listOf("colorPrimary", "colorSecondary", "colorOnSurface").flatMap { text ->
            listOf(text to "android:colorBackground", text to "colorSurface")
        } + listOf("colorOnPrimary" to "colorPrimary", "colorOnSecondary" to "colorSecondary")

        val tooLow = pairs.associateWith { (text, background) ->
            contrast(theme.getValue(text), theme.getValue(background))
        }.filterValues { it < MINIMUM }

        assertTrue("Contrast below $MINIMUM: $tooLow", tooLow.isEmpty())
    }

    private fun contrast(first: String, second: String): Double {
        val (dark, light) = listOf(luminance(first), luminance(second)).sorted()
        return (light + 0.05) / (dark + 0.05)
    }

    private fun luminance(reference: String): Double {
        val rgb = colors.getValue(reference.removePrefix("@color/")).takeLast(6)
        val (red, green, blue) = rgb.chunked(2).map {
            val channel = it.toInt(16) / 255.0
            if (channel <= 0.03928) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue
    }

    private fun items(path: String, tag: String): Map<String, String> {
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File(RES, path)).getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
            .associate { it.getAttribute("name") to it.textContent.trim() }
    }
}
