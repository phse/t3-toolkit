package app.heckit.ide.t3toolkit.typoscript

import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiComment
import com.intellij.psi.util.PsiTreeUtil

/**
 * Typ-Hinweise per Kommentar: `# @var plugin.tx_ext.settings stdWrap` bzw. relativ zum umschließenden Block
 * `@var .tx_ext TEXT`. Für Pfade, deren Typ das Plugin nicht aus Zuweisungen oder der Referenz kennt.
 */
object TsVarAnnotations {
    /** Ein Hinweis mit absoluten Offsets für `@var`, Pfad und Typ. */
    class Var(val tag: TextRange, val pathRange: TextRange, val typeRange: TextRange?, val segments: List<String>, val type: String?)

    private val VAR = Regex("""@var[ \t]+(\.?[A-Za-z0-9_][A-Za-z0-9_\-]*(?:\\?\.[A-Za-z0-9_\-]+)*)(?:[ \t]+([A-Za-z_][A-Za-z0-9_:]*))?""")

    fun of(comment: PsiComment): List<Var> {
        val text = comment.text
        if ("@var" !in text) return emptyList()
        val base = comment.textRange.startOffset
        return VAR.findAll(text).map { m ->
            val path = m.groups[1]!!
            val type = m.groups[2]
            val relative = path.value.startsWith(".")
            val segments = (if (relative) blockPrefix(comment) else emptyList()) + TsTypes.split(path.value)
            Var(
                TextRange(base + m.range.first, base + m.range.first + 4),
                TextRange(base + path.range.first, base + path.range.last + 1),
                type?.let { TextRange(base + it.range.first, base + it.range.last + 1) },
                segments, type?.value,
            )
        }.toList()
    }

    /** Pfad der Blöcke um den Kommentar (`plugin { … }` → [plugin]). */
    private fun blockPrefix(comment: PsiComment): List<String> =
        PsiTreeUtil.getParentOfType(comment, TsBlock::class.java)?.fullSegments().orEmpty()

    /** Typname aus der Referenz zu [name], Groß-/Kleinschreibung egal (`stdwrap` → `stdWrap`). */
    fun canonicalType(name: String): String? =
        TsRef.types[name]?.name ?: TsRef.types.keys.firstOrNull { it.equals(name, ignoreCase = true) }

    /** Typen, die ein Hinweis nennen kann (ohne interne Hilfstypen). */
    fun offeredTypes(): List<String> = TsRef.types.keys.filter { ':' !in it && '.' !in it && !it.startsWith("@") }.sortedBy { it.lowercase() }
}
