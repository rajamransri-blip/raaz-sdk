package com.raaz.app.codegen

/** Persisted visual-designer data, independent of Android UI classes. */
data class DesignerWidgetSpec(
    val id: String,
    val type: String,
    val label: String,
    val x: Float,
    val y: Float,
    val widthDp: Int = -2,
    val heightDp: Int = -2,
    val textSizeSp: Float = 18f,
    val textColor: String = "#1E1B4B",
    val backgroundColor: String = "#E0E7FF",
    val contentDescription: String = "",
    val paddingDp: Int = 4,
    val visible: Boolean = true
)

sealed class DesignerGenerationResult {
    data class Success(val source: String) : DesignerGenerationResult()
    data class Failure(val errors: List<String>) : DesignerGenerationResult()
}

/** Generates editable Android Java from the implemented native widget set. */
object DesignerJavaGenerator {
    val supportedTypes = setOf(
        "TextView", "Button", "ImageView", "EditText", "LinearLayout", "ScrollView",
        "CheckBox", "RadioButton", "Switch", "ProgressBar", "SeekBar", "Spinner"
    )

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
            return DesignerGenerationResult.Failure(unsupported.map { "$it does not have a generated native implementation yet." })
        }
        if (widgets.any { !it.x.isFinite() || !it.y.isFinite() || it.x < 0f || it.y < 0f || it.x > 2000f || it.y > 3000f }) {
            return DesignerGenerationResult.Failure(listOf("One or more widget positions are invalid."))
        }
        if (widgets.any { !isValidDimension(it.widthDp) || !isValidDimension(it.heightDp) }) {
            return DesignerGenerationResult.Failure(listOf("Widget width and height must be -2 (wrap content) or between 1 and 2000 dp."))
        }
        if (widgets.any { it.paddingDp !in 0..128 }) {
            return DesignerGenerationResult.Failure(listOf("Widget padding must be between 0 and 128 dp."))
        }
        if (widgets.any { !it.textSizeSp.isFinite() || it.textSizeSp !in 4f..96f }) {
            return DesignerGenerationResult.Failure(listOf("Text size must be between 4 and 96 sp."))
        }
        val invalidColors = widgets.flatMap { listOf(it.textColor, it.backgroundColor) }
            .distinct().filterNot(::isValidColor)
        if (invalidColors.isNotEmpty()) {
            return DesignerGenerationResult.Failure(listOf("Use six- or eight-digit hex colors such as #FFFFFF or #FF112233."))
        }

        val source = buildString {
            appendLine("package $packageName;")
            appendLine()
            appendLine("import android.app.Activity;")
            appendLine("import android.graphics.Color;")
            appendLine("import android.os.Bundle;")
            appendLine("import android.view.Gravity;")
            appendLine("import android.view.View;")
            appendLine("import android.widget.ArrayAdapter;")
            appendLine("import android.widget.Button;")
            appendLine("import android.widget.CheckBox;")
            appendLine("import android.widget.EditText;")
            appendLine("import android.widget.FrameLayout;")
            appendLine("import android.widget.ImageView;")
            appendLine("import android.widget.LinearLayout;")
            appendLine("import android.widget.ProgressBar;")
            appendLine("import android.widget.RadioButton;")
            appendLine("import android.widget.ScrollView;")
            appendLine("import android.widget.SeekBar;")
            appendLine("import android.widget.Spinner;")
            appendLine("import android.widget.Switch;")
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
                val textColor = "Color.parseColor(${javaStringLiteral(widget.textColor)})"
                val backgroundColor = "Color.parseColor(${javaStringLiteral(widget.backgroundColor)})"
                when (widget.type) {
                    "TextView" -> {
                        appendLine("        TextView $variable = new TextView(this);")
                        appendLine("        $variable.setText($label);")
                        appendLine("        $variable.setTextColor($textColor);")
                        appendLine("        $variable.setTextSize(${widget.textSizeSp}f);")
                        appendLine("        $variable.setBackgroundColor($backgroundColor);")
                    }
                    "Button" -> {
                        appendLine("        Button $variable = new Button(this);")
                        appendLine("        $variable.setText($label);")
                        appendLine("        $variable.setTextColor($textColor);")
                        appendLine("        $variable.setTextSize(${widget.textSizeSp}f);")
                        appendLine("        $variable.setBackgroundColor($backgroundColor);")
                        appendLine("        $variable.setOnClickListener(v -> Toast.makeText(MainActivity.this, ${javaStringLiteral("Clicked: ${widget.label}")}, Toast.LENGTH_SHORT).show());")
                    }
                    "ImageView" -> {
                        appendLine("        ImageView $variable = new ImageView(this);")
                        appendLine("        $variable.setImageResource(android.R.drawable.ic_menu_gallery);")
                        appendLine("        $variable.setScaleType(ImageView.ScaleType.CENTER_INSIDE);")
                        appendLine("        $variable.setBackgroundColor($backgroundColor);")
                    }
                    "EditText" -> {
                        appendLine("        EditText $variable = new EditText(this);")
                        appendLine("        $variable.setHint($label);")
                        appendLine("        $variable.setSingleLine(true);")
                        appendLine("        $variable.setTextColor($textColor);")
                        appendLine("        $variable.setBackgroundColor($backgroundColor);")
                        appendLine("        $variable.setTextSize(${widget.textSizeSp}f);")
                    }
                    "LinearLayout" -> {
                        appendLine("        LinearLayout $variable = new LinearLayout(this);")
                        appendLine("        $variable.setOrientation(LinearLayout.VERTICAL);")
                        appendLine("        $variable.setBackgroundColor($backgroundColor);")
                    }
                    "ScrollView" -> {
                        appendLine("        ScrollView $variable = new ScrollView(this);")
                        appendLine("        $variable.setFillViewport(true);")
                        appendLine("        $variable.setBackgroundColor($backgroundColor);")
                    }
                    "CheckBox" -> {
                        appendLine("        CheckBox $variable = new CheckBox(this);")
                        appendLine("        $variable.setText($label);")
                        appendLine("        $variable.setTextColor($textColor);")
                        appendLine("        $variable.setTextSize(${widget.textSizeSp}f);")
                        appendLine("        $variable.setBackgroundColor($backgroundColor);")
                    }
                    "RadioButton" -> {
                        appendLine("        RadioButton $variable = new RadioButton(this);")
                        appendLine("        $variable.setText($label);")
                        appendLine("        $variable.setTextColor($textColor);")
                        appendLine("        $variable.setTextSize(${widget.textSizeSp}f);")
                        appendLine("        $variable.setBackgroundColor($backgroundColor);")
                    }
                    "Switch" -> {
                        appendLine("        Switch $variable = new Switch(this);")
                        appendLine("        $variable.setText($label);")
                        appendLine("        $variable.setTextColor($textColor);")
                        appendLine("        $variable.setTextSize(${widget.textSizeSp}f);")
                        appendLine("        $variable.setBackgroundColor($backgroundColor);")
                    }
                    "ProgressBar" -> {
                        appendLine("        ProgressBar $variable = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);")
                        appendLine("        $variable.setIndeterminate(false);")
                        appendLine("        $variable.setMax(100);")
                        appendLine("        $variable.setProgress(60);")
                    }
                    "SeekBar" -> {
                        appendLine("        SeekBar $variable = new SeekBar(this);")
                        appendLine("        $variable.setMax(100);")
                        appendLine("        $variable.setProgress(50);")
                        appendLine("        $variable.setBackgroundColor($backgroundColor);")
                    }
                    "Spinner" -> {
                        appendLine("        Spinner $variable = new Spinner(this);")
                        appendLine("        ArrayAdapter<String> adapter$index = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, new String[]{$label});")
                        appendLine("        adapter$index.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);")
                        appendLine("        $variable.setAdapter(adapter$index);")
                    }
                }
                appendLine("        $variable.setId(View.generateViewId());")
                appendLine("        $variable.setTag(${javaStringLiteral(widget.id)});")
                appendLine("        $variable.setContentDescription(${javaStringLiteral(widget.contentDescription)});")
                appendLine("        $variable.setPadding(dp(${widget.paddingDp}f), dp(${widget.paddingDp}f), dp(${widget.paddingDp}f), dp(${widget.paddingDp}f));")
                appendLine("        $variable.setVisibility(View.${if (widget.visible) "VISIBLE" else "GONE"});")
                val width = dimensionExpression(widget.widthDp)
                val height = dimensionExpression(widget.heightDp)
                appendLine("        FrameLayout.LayoutParams params$index = new FrameLayout.LayoutParams($width, $height, Gravity.TOP | Gravity.LEFT);")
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

    private fun dimensionExpression(value: Int): String =
        if (value == -2) "FrameLayout.LayoutParams.WRAP_CONTENT" else "dp(${value}.0f)"

    private fun isValidDimension(value: Int): Boolean = value == -2 || value in 1..2000

    private fun isValidColor(value: String): Boolean = value.matches(Regex("^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$"))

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
