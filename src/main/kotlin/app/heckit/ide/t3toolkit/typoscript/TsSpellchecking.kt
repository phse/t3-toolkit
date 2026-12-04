package app.heckit.ide.t3toolkit.typoscript

import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.spellchecker.inspections.CommentSplitter
import com.intellij.spellchecker.tokenizer.SpellcheckingStrategy
import com.intellij.spellchecker.tokenizer.TokenConsumer
import com.intellij.spellchecker.tokenizer.Tokenizer

/** Rechtschreibprüfung in TypoScript-Kommentaren; Typ-Hinweise (`@var lib.x TEXT`) bleiben außen vor. */
class TsSpellcheckingStrategy : SpellcheckingStrategy(), DumbAware {
    override fun getTokenizer(element: PsiElement): Tokenizer<*> =
        if (element is PsiComment) CommentWithoutHints else EMPTY_TOKENIZER

    private object CommentWithoutHints : Tokenizer<PsiComment>() {
        override fun tokenize(element: PsiComment, consumer: TokenConsumer) {
            val text = element.text
            val base = element.textRange.startOffset
            val hints = TsVarAnnotations.of(element).map { v ->
                TextRange(v.tag.startOffset - base, (v.typeRange ?: v.pathRange).endOffset - base)
            }
            var from = 0
            for (h in hints + TextRange(text.length, text.length)) {
                if (h.startOffset > from) consumer.consumeToken(element, text, false, 0, TextRange(from, h.startOffset), CommentSplitter.getInstance())
                from = maxOf(from, h.endOffset)
            }
        }
    }
}
