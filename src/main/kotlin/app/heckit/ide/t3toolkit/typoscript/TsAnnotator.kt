package app.heckit.ide.t3toolkit.typoscript

import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil

/** Nicht geschlossene Blöcke sowie bekannte Eigenschaften, Zahlen-Schlüssel und Typ-Hinweise (`@var`) farbig. */
class TsAnnotator : Annotator {
    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        when (element) {
            is TsBlock -> if (!element.isClosed) {
                val brace = element.node.findChildByType(TsTokens.LBRACE)?.psi ?: return
                val beforeCondition = PsiTreeUtil.skipWhitespacesAndCommentsForward(element) is TsCondition
                holder.newAnnotation(
                    HighlightSeverity.ERROR,
                    if (beforeCondition) "Block '${element.path?.text}' is not closed before the condition - conditions inside blocks are not supported"
                    else "Missing closing brace for block '${element.path?.text}'",
                ).range(brace).create()
            }
            is TsObjectPath -> highlightSegments(element, holder)
            is PsiComment -> highlightTypeHints(element, holder)
        }
    }

    /** `# @var lib.x TEXT`: Tag und Pfad farbig, unbekannte oder fehlende Typen melden. */
    private fun highlightTypeHints(comment: PsiComment, holder: AnnotationHolder) {
        for (v in TsVarAnnotations.of(comment)) {
            holder.newSilentAnnotation(HighlightSeverity.INFORMATION).range(v.tag).textAttributes(TsColors.DOC_TAG).create()
            holder.newSilentAnnotation(HighlightSeverity.INFORMATION).range(v.pathRange).textAttributes(TsColors.DOC_TAG_VALUE).create()
            val type = v.type
            when {
                type == null || v.typeRange == null -> holder.newAnnotation(HighlightSeverity.WARNING, "Type missing: @var <path> <type>, e.g. TEXT or stdWrap")
                    .range(v.pathRange).create()
                TsVarAnnotations.canonicalType(type) == null -> holder.newAnnotation(HighlightSeverity.WARNING, "Unknown TypoScript type '$type'")
                    .range(v.typeRange).create()
                else -> holder.newSilentAnnotation(HighlightSeverity.INFORMATION).range(v.typeRange).textAttributes(TsColors.OBJECT_TYPE).create()
            }
        }
    }

    private fun highlightSegments(path: TsObjectPath, holder: AnnotationHolder) {
        val segments = path.segmentElements
        if (segments.isEmpty()) return
        val absolute = path.absoluteSegments()
        val offset = absolute.size - segments.size
        if (offset < 0) return
        segments.forEachIndexed { i, seg ->
            val text = seg.text
            val key = when {
                text.all { it.isDigit() } -> TsColors.NUMBER
                TsTypes.isKnownProperty(path.project, absolute.subList(0, offset + i), text, path.containingFile as? TsFile) -> TsColors.PROPERTY
                else -> null
            } ?: return@forEachIndexed
            holder.newSilentAnnotation(HighlightSeverity.INFORMATION).range(seg).textAttributes(key).create()
        }
    }
}
