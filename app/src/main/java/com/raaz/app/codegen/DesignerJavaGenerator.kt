package com.raaz.app.codegen

/** A persisted visual-designer node, deliberately independent of Android UI classes. */
data class DesignerWidgetSpec(
    val type: String,
    val label: String,
    val x: Float,
    val y: Float
)

sealed class DesignerGenerationResult {
    data class Success(val source: String) : DesignerGenerationResult()
    data class Failure(val errors: List<String>) : DesignerGenerationResult()
}

/**
 * Generates a small, editable Java Activity from the subset of designer widgets that currently
 * have real native View implementations. Unsupported palette entries fail validation rather than
 * being silently represented by decorative placeholders.
 */
object DesignerJavaGenerator {
    private val supportedTypes = setOf("TextView", "Button", "EditText")
    private val javaKeywords = setOf(
        "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class",
        "const", "continue", "default", "do", "double", "else", "enum", "extends", "final",
        "finally", "float", "for", "goto", "if", "implements", "import", "instanceof", "int",
        "interface", "long", "native", "new", "package", "private", "protected", "public",
        "return", "short", "static", "strictfp", "super", "switch", "synchronized", "this",
        "throw", "throws", "transient", "try", "void", "volatile", "while", "true", "false", "null"
    )

    fun generate(packageName: String, widgets: List<DesignerWidgetSpec>): DesignerGenerationResult {
        val packageParts = packageName.split('.')
        if (packageParts.isEmpty() || packageParts.any { !isJavaIdentifier(it) || it in javaKeywords }) {
            return DesignerGenerationResult.Failure(listOf("The project package name is not a valid Java package: $packageName"))
        }

        val unsupported = widgets.map { it.type }.distinct().filterNot { it in supportedTypes }
        if (unsupported.isNotEmpty()) {
            return DesignerGenerationResult.Failure(
                unsupported.map { "$it does not have a generated native implementation yet." }
            )
        }
        if (widgets.any { !it.x.isFinite() || !it.y.isFinite() || it.x < 0f || it.y < 0f || it.x > 2000f || it.y > 3000f }) {
            return DesignerGenerationResult.Failure(listOf("One or more widget positions are invalid."))
        }

        val source = buildString {
            appendLine("package $packageName;")
            appendLine()
            appendLine("import android.app.Activity;")
            appendLine("import android.graphics.Color;")
            appendLine("import android.os.Bundle;")
            appendLine("import android.view.Gravity;")
            appendLine("import android.view.View;")
            appendLine("import android.widget.Button;")
            appendLine("import android.widget.EditText;")
            appendLine("import android.widget.FrameLayout;")
            appendLine("import android.widget.TextView;")
            appendLine("import android.widget.Toast;")
            appendLine()
            appendLine("public class MainActivity extends Activity {")
            appendLine("    @Override")
            appendLine("    protected void onCreate(Bundle savedInstanceState) {")
            appendLine("        super.onCreate(savedInstanceState);")
            appendLine("        FrameLayout root = new FrameLayout(this);")
            appendLine("        root.setBackgroundColor(Color.parseColor(\"#0B061A\"));")

            widgets.forEachIndexed { index, widget ->
                val variable = "view$index"
                val label = javaStringLiteral(widget.label)
                when (widget.type) {
                    "TextView" -> {
                        appendLine("        TextView $variable = new TextView(this);")
                        appendLine("        $variable.setText($label);")
                        appendLine("        $variable.setTextColor(Color.WHITE);")
                        appendLine("        $variable.setTextSize(18.0f);")
                    }
                    "Button" -> {
                        appendLine("        Button $variable = new Button(this);")
                        appendLine("        $variable.setText($label);")
                        appendLine("        $variable.setOnClickListener(v -> Toast.makeText(MainActivity.this, ${javaStringLiteral("Clicked: ${widget.label}")}, Toast.LENGTH_SHORT).show());")
                    }
                    "EditText" -> {
                        appendLine("        EditText $variable = new EditText(this);")
                        appendLine("        $variable.setHint($label);")
                        appendLine("        $variable.setSingleLine(true);")
                    }
                }
                appendLine("        $variable.setId(View.generateViewId());")
                appendLine("        FrameLayout.LayoutParams params$index = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT);")
                appendLine("        params$index.leftMargin = dp(${widget.x}f);")
                appendLine("        params$index.topMargin = dp(${widget.y}f);")
                appendLine("        root.addView($variable, params$index);")
            }

            appendLine("        setContentView(root);")
            appendLine("    }")
            appendLine()
            appendLine("    private int dp(float value) {")
            appendLine("        return Math.round(value * getResources().getDisplayMetrics().density);")
            appendLine("    }")
            appendLine("}")
        }
        return DesignerGenerationResult.Success(source)
    }

    private fun isJavaIdentifier(value: String): Boolean {
        if (value.isEmpty() || !(value[0].isLetter() || value[0] == '_' || value[0] == '$')) return false
        return value.drop(1).all { it.isLetterOrDigit() || it == '_' || it == '$' }
    }

    private fun javaStringLiteral(value: String): String = buildString {
        append('"')
        value.forEach { char ->
            when (char) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (char.code < 0x20 || char.code == 0x7f) append(' ') else append(char)
            }
        }
        append('"')
    }
}
