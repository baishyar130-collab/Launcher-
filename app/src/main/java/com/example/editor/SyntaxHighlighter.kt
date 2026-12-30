package com.example.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

// One Dark Pro color palette
object OneDarkPalette {
    val SidebarBg = Color(0xFF21252B)
    val EditorBg = Color(0xFF282C34)
    val ActiveLineBg = Color(0xFF2C313C)
    val TabBarBg = Color(0xFF1E2228)
    val TabActiveBg = Color(0xFF282C34)
    val Border = Color(0xFF3A3F4B)
    val GutterText = Color(0xFF636D83)
    val GutterActiveText = Color(0xFFABB2BF)
    val Foreground = Color(0xFFABB2BF)
    val Keyword = Color(0xFFC678DD)
    val StringLiteral = Color(0xFF98C379)
    val Comment = Color(0xFF5C6370)
    val Number = Color(0xFFD19A66)
    val Function = Color(0xFF61AFEF)
    val Type = Color(0xFFE5C07B)
    val Coral = Color(0xFFE06C75)
    val Cyan = Color(0xFF56B6C2)
}

class OneDarkSyntaxTransformation(
    private val language: EditorLanguage,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = highlightCode(text.text, language)
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}

fun highlightCode(code: String, language: EditorLanguage): AnnotatedString {
    if (code.isEmpty() || language == EditorLanguage.PLAIN) {
        return AnnotatedString(code)
    }

    val builder = buildAnnotatedString {
        append(code)
        when (language) {
            EditorLanguage.PYTHON -> applyPythonHighlighting(this, code)
            EditorLanguage.JAVASCRIPT -> applyJsHighlighting(this, code)
            EditorLanguage.KOTLIN, EditorLanguage.JAVA -> applyKotlinJavaHighlighting(this, code, language == EditorLanguage.KOTLIN)
            EditorLanguage.HTML -> applyHtmlHighlighting(this, code)
            EditorLanguage.CSS -> applyCssHighlighting(this, code)
            EditorLanguage.JSON -> applyJsonHighlighting(this, code)
            EditorLanguage.MARKDOWN -> applyMarkdownHighlighting(this, code)
            EditorLanguage.PLAIN -> Unit
        }
    }
    return builder
}

private val pythonKeywords = Regex(
    "\\b(def|class|return|if|elif|else|for|while|break|continue|pass|import|from|as|try|except|finally|raise|with|lambda|yield|async|await|and|or|not|in|is|None|True|False|global|nonlocal|assert)\\b",
)
private val jsKeywords = Regex(
    "\\b(function|const|let|var|return|if|else|for|while|do|switch|case|break|continue|try|catch|finally|throw|new|class|extends|super|import|export|default|from|async|await|typeof|instanceof|true|false|null|undefined|this|console|document|window)\\b",
)
private val kotlinKeywords = Regex(
    "\\b(package|import|fun|val|var|class|object|interface|data|sealed|enum|return|if|else|when|for|while|do|break|continue|in|is|as|try|catch|finally|throw|null|true|false|this|super|override|private|public|protected|internal|companion|suspend|inline|lateinit)\\b",
)
private val javaKeywords = Regex(
    "\\b(package|import|class|interface|enum|extends|implements|public|private|protected|static|final|void|return|if|else|switch|case|for|while|do|break|continue|new|try|catch|finally|throw|throws|null|true|false|this|super|int|long|double|float|boolean|char|byte|short)\\b",
)

private val numberRegex = Regex("\\b\\d+(\\.\\d+)?([fFdDlL])?\\b")
private val funcCallRegex = Regex("\\b([a-zA-Z_][a-zA-Z0-9_]*)\\s*(?=\\()")
private val typeRegex = Regex("\\b[A-Z][a-zA-Z0-9_]*\\b")
private val doubleStringRegex = Regex("\"(?:\\\\.|[^\"\\\\])*\"")
private val singleStringRegex = Regex("'(?:\\\\.|[^'\\\\])*'")
private val backtickStringRegex = Regex("`(?:\\\\.|[^`\\\\])*`")
private val slashCommentRegex = Regex("//[^\\n]*")
private val blockCommentRegex = Regex("/\\*[\\s\\S]*?\\*/")
private val hashCommentRegex = Regex("#[^\\n]*")

private fun AnnotatedString.Builder.applyRegex(
    text: String,
    regex: Regex,
    style: SpanStyle,
) {
    regex.findAll(text).forEach { match ->
        if (match.range.first <= match.range.last) {
            addStyle(style, match.range.first, match.range.last + 1)
        }
    }
}

private fun applyPythonHighlighting(builder: AnnotatedString.Builder, code: String) {
    val kwStyle = SpanStyle(color = OneDarkPalette.Keyword, fontWeight = FontWeight.Medium)
    val strStyle = SpanStyle(color = OneDarkPalette.StringLiteral)
    val numStyle = SpanStyle(color = OneDarkPalette.Number)
    val fnStyle = SpanStyle(color = OneDarkPalette.Function)
    val typeStyle = SpanStyle(color = OneDarkPalette.Type)
    val commentStyle = SpanStyle(color = OneDarkPalette.Comment, fontStyle = FontStyle.Italic)
    val decoStyle = SpanStyle(color = OneDarkPalette.Cyan)

    builder.applyRegex(code, typeRegex, typeStyle)
    builder.applyRegex(code, funcCallRegex, fnStyle)
    builder.applyRegex(code, pythonKeywords, kwStyle)
    builder.applyRegex(code, numberRegex, numStyle)
    builder.applyRegex(code, Regex("@[a-zA-Z_][a-zA-Z0-9_.]*"), decoStyle)
    builder.applyRegex(code, singleStringRegex, strStyle)
    builder.applyRegex(code, doubleStringRegex, strStyle)
    builder.applyRegex(code, hashCommentRegex, commentStyle)
}

private fun applyJsHighlighting(builder: AnnotatedString.Builder, code: String) {
    val kwStyle = SpanStyle(color = OneDarkPalette.Keyword, fontWeight = FontWeight.Medium)
    val strStyle = SpanStyle(color = OneDarkPalette.StringLiteral)
    val numStyle = SpanStyle(color = OneDarkPalette.Number)
    val fnStyle = SpanStyle(color = OneDarkPalette.Function)
    val typeStyle = SpanStyle(color = OneDarkPalette.Type)
    val commentStyle = SpanStyle(color = OneDarkPalette.Comment, fontStyle = FontStyle.Italic)

    builder.applyRegex(code, typeRegex, typeStyle)
    builder.applyRegex(code, funcCallRegex, fnStyle)
    builder.applyRegex(code, jsKeywords, kwStyle)
    builder.applyRegex(code, numberRegex, numStyle)
    builder.applyRegex(code, backtickStringRegex, strStyle)
    builder.applyRegex(code, singleStringRegex, strStyle)
    builder.applyRegex(code, doubleStringRegex, strStyle)
    builder.applyRegex(code, blockCommentRegex, commentStyle)
    builder.applyRegex(code, slashCommentRegex, commentStyle)
}

private fun applyKotlinJavaHighlighting(
    builder: AnnotatedString.Builder,
    code: String,
    isKotlin: Boolean,
) {
    val kwStyle = SpanStyle(color = OneDarkPalette.Keyword, fontWeight = FontWeight.Medium)
    val strStyle = SpanStyle(color = OneDarkPalette.StringLiteral)
    val numStyle = SpanStyle(color = OneDarkPalette.Number)
    val fnStyle = SpanStyle(color = OneDarkPalette.Function)
    val typeStyle = SpanStyle(color = OneDarkPalette.Type)
    val commentStyle = SpanStyle(color = OneDarkPalette.Comment, fontStyle = FontStyle.Italic)
    val annStyle = SpanStyle(color = OneDarkPalette.Cyan)

    builder.applyRegex(code, typeRegex, typeStyle)
    builder.applyRegex(code, funcCallRegex, fnStyle)
    builder.applyRegex(code, if (isKotlin) kotlinKeywords else javaKeywords, kwStyle)
    builder.applyRegex(code, numberRegex, numStyle)
    builder.applyRegex(code, Regex("@[A-Za-z_][A-Za-z0-9_]*"), annStyle)
    builder.applyRegex(code, doubleStringRegex, strStyle)
    builder.applyRegex(code, singleStringRegex, strStyle)
    builder.applyRegex(code, blockCommentRegex, commentStyle)
    builder.applyRegex(code, slashCommentRegex, commentStyle)
}

private fun applyHtmlHighlighting(builder: AnnotatedString.Builder, code: String) {
    val tagStyle = SpanStyle(color = OneDarkPalette.Coral)
    val attrStyle = SpanStyle(color = OneDarkPalette.Number)
    val strStyle = SpanStyle(color = OneDarkPalette.StringLiteral)
    val commentStyle = SpanStyle(color = OneDarkPalette.Comment, fontStyle = FontStyle.Italic)
    val punctStyle = SpanStyle(color = OneDarkPalette.Foreground)

    builder.applyRegex(code, Regex("</?[a-zA-Z0-9!-]+"), tagStyle)
    builder.applyRegex(code, Regex("\\s([a-zA-Z-:]+)(?==)"), attrStyle)
    builder.applyRegex(code, Regex("[<>]"), punctStyle)
    builder.applyRegex(code, doubleStringRegex, strStyle)
    builder.applyRegex(code, singleStringRegex, strStyle)
    builder.applyRegex(code, Regex("<!--[\\s\\S]*?-->"), commentStyle)
}

private fun applyCssHighlighting(builder: AnnotatedString.Builder, code: String) {
    val selectorStyle = SpanStyle(color = OneDarkPalette.Coral)
    val propStyle = SpanStyle(color = OneDarkPalette.Cyan)
    val valStyle = SpanStyle(color = OneDarkPalette.Number)
    val strStyle = SpanStyle(color = OneDarkPalette.StringLiteral)
    val commentStyle = SpanStyle(color = OneDarkPalette.Comment, fontStyle = FontStyle.Italic)

    builder.applyRegex(code, Regex("([.#]?[a-zA-Z0-9_-]+)\\s*(?=\\{)"), selectorStyle)
    builder.applyRegex(code, Regex("\\b([a-z-]+)\\s*(?=:)"), propStyle)
    builder.applyRegex(code, Regex("#[0-9a-fA-F]{3,8}\\b"), valStyle)
    builder.applyRegex(code, numberRegex, valStyle)
    builder.applyRegex(code, doubleStringRegex, strStyle)
    builder.applyRegex(code, singleStringRegex, strStyle)
    builder.applyRegex(code, blockCommentRegex, commentStyle)
}

private fun applyJsonHighlighting(builder: AnnotatedString.Builder, code: String) {
    val keyStyle = SpanStyle(color = OneDarkPalette.Coral)
    val strStyle = SpanStyle(color = OneDarkPalette.StringLiteral)
    val numStyle = SpanStyle(color = OneDarkPalette.Number)
    val boolStyle = SpanStyle(color = OneDarkPalette.Keyword)

    builder.applyRegex(code, doubleStringRegex, strStyle)
    builder.applyRegex(code, Regex("\"(?:\\\\.|[^\"\\\\])*\"\\s*(?=:)"), keyStyle)
    builder.applyRegex(code, Regex("\\b(true|false|null)\\b"), boolStyle)
    builder.applyRegex(code, numberRegex, numStyle)
}

private fun applyMarkdownHighlighting(builder: AnnotatedString.Builder, code: String) {
    val headingStyle = SpanStyle(color = OneDarkPalette.Coral, fontWeight = FontWeight.Bold)
    val boldStyle = SpanStyle(color = OneDarkPalette.Type, fontWeight = FontWeight.Bold)
    val codeStyle = SpanStyle(color = OneDarkPalette.StringLiteral)
    val linkStyle = SpanStyle(color = OneDarkPalette.Function)

    builder.applyRegex(code, Regex("(?m)^#{1,6}\\s.*$"), headingStyle)
    builder.applyRegex(code, Regex("\\*\\*[^*]+\\*\\*"), boldStyle)
    builder.applyRegex(code, backtickStringRegex, codeStyle)
    builder.applyRegex(code, Regex("\\[[^\\]]+\\]\\([^)]+\\)"), linkStyle)
}
