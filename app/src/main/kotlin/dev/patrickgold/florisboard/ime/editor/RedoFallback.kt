package dev.patrickgold.florisboard.ime.editor

/**
 * Respaldo del «rehacer» de la barra (CP031). La flecha manda Ctrl+Shift+Z y quien rehace es la app; hay apps
 * de notas que atienden Ctrl+Z pero ignoran Ctrl+Shift+Z, y el texto deshecho no volvía. Por eso se recuerda
 * cómo estaba el texto antes de cada «deshacer» y, si la app no rehace, el teclado lo repone.
 */
class RedoFallback(private val maxSteps: Int = 20) {

    /** Un «deshacer» que sí cambió el texto: cómo estaba antes y cómo quedó. */
    data class Step(val before: String, val after: String)

    /** Lo que repone un paso: en el texto actual, el tramo [start, end) pasa a ser [text]. */
    data class Patch(val start: Int, val end: Int, val text: String)

    private val steps = ArrayDeque<Step>()

    fun recordUndo(before: String?, after: String?) {
        if (before == null || after == null || before == after) return
        // Si el texto cambió desde el último deshacer (se escribió algo), los pasos viejos ya no se pueden rehacer.
        if (steps.lastOrNull()?.after != before) steps.clear()
        steps.addLast(Step(before, after))
        if (steps.size > maxSteps) steps.removeFirst()
    }

    /** El paso a rehacer si el texto sigue como lo dejó el último deshacer; si cambió, ya no hay nada que rehacer. */
    fun pending(current: String?): Step? {
        val step = steps.lastOrNull() ?: return null
        if (step.after != current) {
            steps.clear()
            return null
        }
        return step
    }

    /** El paso [step] ya se rehízo (lo hizo la app o el teclado). */
    fun redone(step: Step) {
        if (steps.lastOrNull() == step) steps.removeLast()
    }

    fun clear() = steps.clear()

    companion object {
        /** El tramo mínimo que hay que cambiar en [Step.after] para volver a [Step.before]. */
        fun patchFor(step: Step): Patch {
            val now = step.after
            val target = step.before
            var prefix = 0
            while (prefix < now.length && prefix < target.length && now[prefix] == target[prefix]) prefix++
            var suffix = 0
            while (suffix < now.length - prefix && suffix < target.length - prefix &&
                now[now.length - 1 - suffix] == target[target.length - 1 - suffix]
            ) suffix++
            return Patch(prefix, now.length - suffix, target.substring(prefix, target.length - suffix))
        }
    }
}
