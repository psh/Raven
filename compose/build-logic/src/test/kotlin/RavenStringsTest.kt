import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The strings of composeResources/values*: one Raven CSV, and Res.string and Res.plurals. */
class RavenStringsTest {
    private val root: File = Files.createTempDirectory("raven-strings").toFile()

    @AfterTest
    fun removeTheFixture() {
        root.deleteRecursively()
    }

    private fun strings(folder: String, xml: String) {
        File(root, folder).mkdirs()
        File(root, "$folder/strings.xml").writeText("<resources>\n$xml\n</resources>\n")
    }

    @Test
    fun everyLanguageBecomesAColumnTheDefaultFirst() {
        strings(
            "values",
            """
            <string name="app_name">Notes</string>
            <string name="greeting">Hello, %1${'$'}s! You have %2${'$'}d notes</string>
            <string name="quote">Don\'t say \"no\", {x}</string>
            <plurals name="notes"><item quantity="one">%d note</item><item quantity="other">%d notes</item></plurals>
            """.trimIndent(),
        )
        strings("values-fr", """<string name="greeting">Bonjour, %1${'$'}s !</string>""")
        strings("values-pt-rBR", """<string name="app_name">Notas</string>""")
        val table = stringTable(root, "en")
        assertEquals(listOf("app_name", "greeting", "quote"), table.strings)
        assertEquals(listOf("notes"), table.plurals)
        assertEquals(
            """
            key,en,fr,pt-BR
            app_name,Notes,,Notas
            greeting,"Hello, {0}! You have {1} notes","Bonjour, {0} !",
            quote,"Don't say ""no"", {{x}",,
            notes.one,{{0} note,,
            notes.other,{{0} notes,,

            """.trimIndent(),
            table.csv,
        )
    }

    @Test
    fun resGetsTheNamesAndTheTable() {
        strings("values", """<string name="title">Title</string><plurals name="files"><item quantity="other">%d files</item></plurals>""")
        val source = resClassSource("app.generated.resources", root, strings = stringTable(root, "en"))
        assertTrue("public val title: StringResource = StringResource(\"title\")" in source, source)
        assertTrue("public val files: PluralStringResource = PluralStringResource(\"files\")" in source, source)
        assertTrue("init { registerStringTable(STRINGS_CSV) }" in source, source)
        assertTrue("private const val STRINGS_CSV: String = \"key,en\\ntitle,Title\\nfiles.other,{{0} files\\n\"" in source, source)
    }

    @Test
    fun aValuesFolderNamesItsLanguage() {
        assertEquals("", valuesLanguage("values"))
        assertEquals("fr", valuesLanguage("values-fr"))
        assertEquals("pt-BR", valuesLanguage("values-pt-rBR"))
        assertEquals(null, valuesLanguage("drawable"))
    }
}
