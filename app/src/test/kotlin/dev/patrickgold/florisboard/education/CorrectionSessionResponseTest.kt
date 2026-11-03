/*
 * Copyright (C) 2026 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.patrickgold.florisboard.education

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class CorrectionSessionResponseTest : FunSpec({
    test("rich suggestion options take priority and are deduped and capped at three") {
        val response = response(
            suggestionOptions = listOf(
                CorrectionSuggestionOption("tuvo", recommended = true),
                CorrectionSuggestionOption("tubo"),
                CorrectionSuggestionOption("tuvo"),
                CorrectionSuggestionOption("otra"),
                CorrectionSuggestionOption("extra"),
            ),
        )

        val options = response.displayOptions()

        options.map { it.text } shouldBe listOf("tuvo", "tubo", "otra")
        options.first().recommended shouldBe true
    }

    test("blank rich options are ignored") {
        val response = response(
            suggestionOptions = listOf(
                CorrectionSuggestionOption("   "),
                CorrectionSuggestionOption("tuvo"),
            ),
        )

        response.displayOptions().map { it.text } shouldBe listOf("tuvo")
    }

    test("falls back to plain suggestions with the first one recommended") {
        val response = response(
            suggestions = listOf("tuvo", "tubo", "tuvo"),
        )

        val options = response.displayOptions()

        options.map { it.text } shouldBe listOf("tuvo", "tubo")
        options[0].recommended shouldBe true
        options[1].recommended shouldBe false
    }

    test("falls back to the corrected text when there are no suggestions") {
        val response = response(correctedText = "tuvo")

        val options = response.displayOptions()

        options.map { it.text } shouldBe listOf("tuvo")
        options.single().recommended shouldBe true
    }

    test("plain suggestions are capped at MaxDisplayOptions even after dropping the original text") {
        MaxDisplayOptions shouldBe 3
        val response = response(
            suggestions = listOf("Está bien", "Esta bien", "Estaba bien", "Está bien!", "Esta bien!"),
        )

        val options = response.displayOptions().filter { it.text != "texto" }.take(MaxDisplayOptions)

        options.map { it.text } shouldBe listOf("Está bien", "Esta bien", "Estaba bien")
        options.size shouldBe MaxDisplayOptions
        options.first().recommended shouldBe true
    }

    test("ambiguous sentence: when the AI recommends leaving it, the remaining bubble is not recommended") {
        // Respuesta real del backend para "termino el trabajo hoy" (2-nov-2026).
        val response = response(
            originalText = "termino el trabajo hoy",
            suggestionOptions = listOf(
                CorrectionSuggestionOption("termino el trabajo hoy", recommended = true),
                CorrectionSuggestionOption("terminó el trabajo hoy", recommended = false),
            ),
        )

        val bubbles = response.bubbleOptions("termino el trabajo hoy")

        bubbles.map { it.text } shouldBe listOf("terminó el trabajo hoy")
        bubbles.single().recommended shouldBe false
    }

    test("bubbles keep the backend recommendation when it is a change") {
        val response = response(
            originalText = "tubo un perro",
            suggestionOptions = listOf(
                CorrectionSuggestionOption("tuvo un perro", recommended = true),
                CorrectionSuggestionOption("tubo un perro", recommended = false),
                CorrectionSuggestionOption("tuve un perro", recommended = false),
            ),
        )

        val bubbles = response.bubbleOptions("tubo un perro")

        bubbles.map { it.text } shouldBe listOf("tuvo un perro", "tuve un perro")
        bubbles.map { it.recommended } shouldBe listOf(true, false)
    }
})

private fun response(
    correctedText: String = "texto",
    suggestions: List<String> = emptyList(),
    suggestionOptions: List<CorrectionSuggestionOption> = emptyList(),
    originalText: String = "texto",
) = CorrectionSessionResponse(
    sessionId = "s1",
    originalText = originalText,
    correctedText = correctedText,
    suggestions = suggestions,
    suggestionOptions = suggestionOptions,
)
