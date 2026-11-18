package dev.patrickgold.florisboard.ime.editor

import dev.patrickgold.florisboard.ime.editor.RedoFallback.Patch
import dev.patrickgold.florisboard.ime.editor.RedoFallback.Step
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class RedoFallbackTest : FunSpec({
    test("CP031: rehacer repone «y comimos» al final de la nota") {
        val step = Step(before = "Fuimos al parque y comimos", after = "Fuimos al parque")
        RedoFallback.patchFor(step) shouldBe Patch(16, 16, " y comimos")
    }

    test("rehacer un borrado vuelve a quitar el texto") {
        RedoFallback.patchFor(Step(before = "hola", after = "hola mundo")) shouldBe Patch(4, 10, "")
    }

    test("rehacer un cambio en medio solo toca ese tramo") {
        RedoFallback.patchFor(Step(before = "fui a la plaza", after = "fui a la playa")) shouldBe Patch(12, 13, "z")
    }

    test("con letras repetidas en el borde el tramo sigue siendo válido") {
        val patch = RedoFallback.patchFor(Step(before = "aaa", after = "aa"))
        ("aa".substring(0, patch.start) + patch.text + "aa".substring(patch.end)) shouldBe "aaa"
    }

    test("solo se rehace si el texto sigue como lo dejó el deshacer") {
        val fallback = RedoFallback()
        fallback.recordUndo(before = "hola y comimos", after = "hola")
        fallback.pending("hola") shouldBe Step("hola y comimos", "hola")
        fallback.pending("hola mundo").shouldBeNull()
        // Escribir después del deshacer descarta los pasos viejos.
        fallback.pending("hola").shouldBeNull()
    }

    test("varios deshacer se rehacen en orden inverso") {
        val fallback = RedoFallback()
        fallback.recordUndo("abc", "ab")
        fallback.recordUndo("ab", "a")
        val first = fallback.pending("a")!!
        first shouldBe Step("ab", "a")
        fallback.redone(first)
        fallback.pending("ab") shouldBe Step("abc", "ab")
    }

    test("un deshacer que no cambió nada no se guarda") {
        val fallback = RedoFallback()
        fallback.recordUndo("hola", "hola")
        fallback.recordUndo(null, "hola")
        fallback.pending("hola").shouldBeNull()
    }

    test("un deshacer tras escribir empieza una pila nueva") {
        val fallback = RedoFallback()
        fallback.recordUndo("abc", "ab")
        fallback.recordUndo("xyz", "xy")
        fallback.pending("xy") shouldBe Step("xyz", "xy")
        fallback.redone(Step("xyz", "xy"))
        fallback.pending("xyz").shouldBeNull()
    }

    test("la pila no crece sin límite") {
        val fallback = RedoFallback(maxSteps = 2)
        fallback.recordUndo("abcd", "abc")
        fallback.recordUndo("abc", "ab")
        fallback.recordUndo("ab", "a")
        fallback.redone(fallback.pending("a")!!)
        fallback.redone(fallback.pending("ab")!!)
        fallback.pending("abc").shouldBeNull()
    }
})
