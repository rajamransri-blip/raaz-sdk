package com.raaz.app.codegen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignerJavaGeneratorTest {
    @Test
    fun generatesNativeViewsAtSavedPositionsAndButtonToastBehavior() {
        val result = DesignerJavaGenerator.generate(
            "com.example.demo",
            listOf(
                DesignerWidgetSpec("TextView", "Welcome", 12f, 34f),
                DesignerWidgetSpec("Button", "Tap me", 20f, 90f),
                DesignerWidgetSpec("EditText", "Name", 10f, 140f)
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
    }

    @Test
    fun escapesUserTextBeforeEmbeddingItInJavaSource() {
        val result = DesignerJavaGenerator.generate(
            "com.example.demo",
            listOf(DesignerWidgetSpec("TextView", "Say \"hi\"\\now\nnext", 0f, 0f))
        )

        assertTrue(result is DesignerGenerationResult.Success)
        val source = (result as DesignerGenerationResult.Success).source
        assertTrue(source.contains("view0.setText(\"Say \\\"hi\\\"\\\\now\\nnext\");"))
    }

    @Test
    fun rejectsUnsupportedPaletteWidgetInsteadOfGeneratingAPlaceholder() {
        val result = DesignerJavaGenerator.generate(
            "com.example.demo",
            listOf(DesignerWidgetSpec("ImageView", "Image", 10f, 10f))
        )

        assertTrue(result is DesignerGenerationResult.Failure)
        val errors = (result as DesignerGenerationResult.Failure).errors
        assertEquals(1, errors.size)
        assertTrue(errors.single().contains("ImageView"))
    }

    @Test
    fun rejectsInvalidPackageAndNonFiniteCoordinates() {
        val invalidPackage = DesignerJavaGenerator.generate("com.example.class", emptyList())
        assertTrue(invalidPackage is DesignerGenerationResult.Failure)

        val invalidPosition = DesignerJavaGenerator.generate(
            "com.example.demo",
            listOf(DesignerWidgetSpec("Button", "Tap", Float.NaN, 5f))
        )
        assertTrue(invalidPosition is DesignerGenerationResult.Failure)
        assertFalse(invalidPosition is DesignerGenerationResult.Success)
    }
}
