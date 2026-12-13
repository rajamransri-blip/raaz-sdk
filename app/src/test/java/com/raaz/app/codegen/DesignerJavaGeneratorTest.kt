package com.raaz.app.codegen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignerJavaGeneratorTest {
    @Test
    fun generatesNativeViewsAtSavedPositionsAndButtonToastBehavior() {
        val result = DesignerJavaGenerator.generate(
            "com.example.demo",
            listOf(
                DesignerWidgetSpec("title-id", "TextView", "Welcome", 12f, 34f),
                DesignerWidgetSpec("button-id", "Button", "Tap me", 20f, 90f),
                DesignerWidgetSpec("input-id", "EditText", "Name", 10f, 140f)
            )
        )

        assertTrue(result is DesignerGenerationResult.Success)
        val source = (result as DesignerGenerationResult.Success).source
        assertTrue(source.contains("package com.example.demo;"))
        assertTrue(source.contains("view0.setText(\"Welcome\");"))
        assertTrue(source.contains("params0.leftMargin = dp(12.0f);"))
        assertTrue(source.contains("params0.topMargin = dp(34.0f);"))
        assertTrue(source.contains("view1.setOnClickListener"))
        assertTrue(source.contains("Toast.makeText(MainActivity.this, \"Clicked: Tap me\""))
        assertTrue(source.contains("view2.setHint(\"Name\");"))
        assertTrue(source.contains("view1.setTag(\"button-id\");"))
    }

    @Test
    fun generatesAllCatalogWidgetsAsNativeAndroidViews() {
        val widgets = DesignerJavaGenerator.supportedTypes.mapIndexed { index, type ->
            DesignerWidgetSpec("id-$index", type, type, 4f, 8f)
        }
        val result = DesignerJavaGenerator.generate("com.example.demo", widgets)

        assertTrue(result is DesignerGenerationResult.Success)
        val source = (result as DesignerGenerationResult.Success).source
        listOf(
            "new TextView(this)", "new Button(this)", "new ImageView(this)", "new EditText(this)",
            "new LinearLayout(this)", "new ScrollView(this)", "new CheckBox(this)",
            "new RadioButton(this)", "new Switch(this)", "new ProgressBar(this,",
            "new SeekBar(this)", "new Spinner(this)"
        ).forEach { assertTrue("Missing generated implementation: $it", source.contains(it)) }
    }

    @Test
    fun generatedSourceUsesEditableDimensionsAndColors() {
        val result = DesignerJavaGenerator.generate(
            "com.example.demo",
            listOf(
                DesignerWidgetSpec(
                    id = "title",
                    type = "TextView",
                    label = "RAAZ",
                    x = 12f,
                    y = 34f,
                    widthDp = 120,
                    heightDp = 48,
                    textSizeSp = 22f,
                    textColor = "#FFFFFF",
                    backgroundColor = "#7C3AED"
                )
            )
        )
        assertTrue(result is DesignerGenerationResult.Success)
        val source = (result as DesignerGenerationResult.Success).source
        assertTrue(source.contains("setTextColor(Color.parseColor(\"#FFFFFF\"))"))
        assertTrue(source.contains("setTextSize(22.0f)"))
        assertTrue(source.contains("setBackgroundColor(Color.parseColor(\"#7C3AED\"))"))
        assertTrue(source.contains("new FrameLayout.LayoutParams(dp(120.0f), dp(48.0f),"))
    }

    @Test
    fun generatesAccessibilityPaddingAndVisibilityProperties() {
        val result = DesignerJavaGenerator.generate(
            "com.example.demo",
            listOf(
                DesignerWidgetSpec(
                    id = "hero-image",
                    type = "ImageView",
                    label = "Hero",
                    x = 0f,
                    y = 0f,
                    contentDescription = "Product illustration",
                    paddingDp = 12,
                    visible = false
                )
            )
        )

        assertTrue(result is DesignerGenerationResult.Success)
        val source = (result as DesignerGenerationResult.Success).source
        assertTrue(source.contains("view0.setContentDescription(\"Product illustration\");"))
        assertTrue(source.contains("view0.setPadding(dp(12f), dp(12f), dp(12f), dp(12f));"))
        assertTrue(source.contains("view0.setVisibility(View.GONE);"))
    }

    @Test
    fun escapesUserTextBeforeEmbeddingItInJavaSource() {
        val result = DesignerJavaGenerator.generate(
            "com.example.demo",
            listOf(DesignerWidgetSpec("text-id", "TextView", "Say \"hi\"\\now\nnext", 0f, 0f))
        )

        assertTrue(result is DesignerGenerationResult.Success)
        val source = (result as DesignerGenerationResult.Success).source
        assertTrue(source.contains("view0.setText(\"Say \\\"hi\\\"\\\\now\\nnext\");"))
    }

    @Test
    fun rejectsInvalidPackageWidgetsDimensionsColorsAndCoordinates() {
        assertTrue(DesignerJavaGenerator.generate("com.example.class", emptyList()) is DesignerGenerationResult.Failure)
        assertTrue(
            DesignerJavaGenerator.generate("com.example.demo", listOf(DesignerWidgetSpec("id", "RecyclerView", "List", 0f, 0f)))
                is DesignerGenerationResult.Failure
        )
        assertTrue(
            DesignerJavaGenerator.generate("com.example.demo", listOf(DesignerWidgetSpec("id", "Button", "Tap", Float.NaN, 5f)))
                is DesignerGenerationResult.Failure
        )
        assertTrue(
            DesignerJavaGenerator.generate("com.example.demo", listOf(DesignerWidgetSpec("id", "Button", "Tap", 0f, 0f, widthDp = 0)))
                is DesignerGenerationResult.Failure
        )
        assertTrue(
            DesignerJavaGenerator.generate("com.example.demo", listOf(DesignerWidgetSpec("id", "TextView", "Text", 0f, 0f, textColor = "purple")))
                is DesignerGenerationResult.Failure
        )
        assertTrue(
            DesignerJavaGenerator.generate("com.example.demo", listOf(DesignerWidgetSpec("id", "TextView", "Text", 0f, 0f, paddingDp = 129)))
                is DesignerGenerationResult.Failure
        )
        assertEquals(12, DesignerJavaGenerator.supportedTypes.size)
    }
}
