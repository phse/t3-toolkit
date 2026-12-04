package app.heckit.ide.t3toolkit.fluid

import com.intellij.codeInspection.InspectionManager
import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.codeInspection.ProblemDescriptor
import com.intellij.codeInspection.ProblemHighlightType
import com.intellij.lang.injection.InjectedLanguageManager
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.xml.XmlAttributeValue
import com.intellij.psi.xml.XmlTag
import com.intellij.psi.xml.XmlText

/**
 * Syntaxfehler in Fluid-Ausdrücken: nicht geschlossene `{` oder Strings, fehlende bzw. überzählige `)`. Fluid bricht dabei
 * nicht ab, sondern gibt den Ausdruck als Text aus - daher Warnung. In `<script>`/`<style>` nur Klammern in eindeutigen
 * Fluid-Ausdrücken, `<f:comment>` und CDATA bleiben außen vor.
 */
class FluidSyntaxInspection : LocalInspectionTool() {
    override fun checkFile(file: PsiFile, manager: InspectionManager, isOnTheFly: Boolean): Array<ProblemDescriptor>? {
        if (InjectedLanguageManager.getInstance(file.project).isInjectedFragment(file)) return null
        if (file.language != file.viewProvider.baseLanguage) return null
        if (FluidInline.otherFluidPluginActive() || !FluidInline.isFluidFile(file)) return null
        val text = file.viewProvider.contents
        val problems = ArrayList<ProblemDescriptor>()
        PsiTreeUtil.findChildrenOfAnyType(file, XmlText::class.java, XmlAttributeValue::class.java).forEach { element ->
            if (isInComment(element)) return@forEach
            val tagName = PsiTreeUtil.getParentOfType(element, XmlTag::class.java)?.name?.lowercase()
            val range = when (element) {
                is XmlAttributeValue -> element.valueTextRange
                else -> element.textRange
            }
            if (element is XmlText && "<![CDATA[" in element.text) return@forEach
            val strict = element is XmlText && (tagName == "script" || tagName == "style")
            FluidInline.syntaxProblems(text, range.startOffset, range.endOffset, strict, inText = element is XmlText).forEach { p ->
                problems += manager.createProblemDescriptor(file, TextRange(p.start, p.end), p.message,
                    ProblemHighlightType.GENERIC_ERROR_OR_WARNING, isOnTheFly)
            }
        }
        return problems.toTypedArray()
    }

    private fun isInComment(element: com.intellij.psi.PsiElement): Boolean {
        var tag = PsiTreeUtil.getParentOfType(element, XmlTag::class.java)
        while (tag != null) {
            if (tag.name == "f:comment") return true
            tag = PsiTreeUtil.getParentOfType(tag, XmlTag::class.java)
        }
        return false
    }
}
