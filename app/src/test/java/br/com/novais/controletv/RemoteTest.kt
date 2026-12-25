package br.com.novais.controletv

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class RemoteTest {

    /** Remonta o quadro na notação das tabelas LIRC (bit mais significativo primeiro). */
    private fun lirc(command: Int): String {
        val f = Samsung32.frame(command)
        var v = 0L
        for (i in 0 until 32) v = (v shl 1) or (if (f[3 + 2 * i] > 1000) 1L else 0L)
        return "%08X".format(v)
    }

    @Test fun framesMatchPublishedCodes() {
        mapOf(
            Samsung32.POWER to "E0E040BF", Samsung32.SOURCE to "E0E0807F",
            Samsung32.MUTE to "E0E0F00F", Samsung32.VOL_UP to "E0E0E01F",
            Samsung32.VOL_DOWN to "E0E0D02F", Samsung32.CH_UP to "E0E048B7",
            Samsung32.CH_DOWN to "E0E008F7", Samsung32.UP to "E0E006F9",
            Samsung32.DOWN to "E0E08679", Samsung32.LEFT to "E0E0A659",
            Samsung32.RIGHT to "E0E046B9", Samsung32.OK to "E0E016E9",
            Samsung32.BACK to "E0E01AE5", Samsung32.RED to "E0E036C9",
            Samsung32.GREEN to "E0E028D7", Samsung32.YELLOW to "E0E0A857",
            Samsung32.BLUE to "E0E06897",
        ).forEach { (command, code) -> assertEquals(code, lirc(command)) }
        val digits = listOf("8877", "20DF", "A05F", "609F", "10EF", "906F", "50AF", "30CF", "B04F", "708F")
        digits.forEachIndexed { i, code -> assertEquals("E0E0$code", lirc(Samsung32.DIGITS[i])) }
    }

    @Test fun patternIsValidForAndroid() {
        val f = Samsung32.frame(Samsung32.POWER)
        assertEquals(68, f.size)
        assertTrue(f.all { it > 0 })
        assertTrue(f.sum() * 2 < 2_000_000)
    }

    private fun find(v: View, description: String): View? {
        if (v.contentDescription?.startsWith(description) == true) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i), description)?.let { return it }
        return null
    }

    private fun shot(root: View, name: String) {
        root.measure(
            View.MeasureSpec.makeMeasureSpec(786, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1704, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 786, 1704)
        val bmp = Bitmap.createBitmap(786, 1704, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        val out = File("build/screenshots").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun screenRendersAndEveryKeyIsClickable() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val root = activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
        shot(root, "controle")
        listOf(
            "Ligar", "Mudo", "Fonte", "Direcional", "Voltar", "Início", "Reproduzir",
            "Aumentar volume", "Diminuir volume", "Próximo canal", "Canal anterior", "Netflix", "Prime",
        ).forEach { assertTrue(it, find(root, it)!!.performClick()) }
        find(root, "Mostrar números")!!.performClick()
        shot(root, "numeros")
        find(root, "Mostrar teclas coloridas")!!.performClick()
        shot(root, "cores")
    }
}
