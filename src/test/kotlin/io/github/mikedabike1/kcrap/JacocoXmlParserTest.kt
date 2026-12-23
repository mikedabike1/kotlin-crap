package io.github.mikedabike1.kcrap

import kotlin.test.Test
import kotlin.test.assertEquals

class JacocoXmlParserTest {
    @Test
    fun `parses line coverage entries from jacoco xml`() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <report name="demo">
              <package name="com/example">
                <class name="com/example/Service">
                  <method name="compute" desc="(I)I" line="10">
                    <counter type="LINE" missed="2" covered="8"/>
                  </method>
                  <method name="helper" desc="()V" line="20">
                    <counter type="INSTRUCTION" missed="5" covered="5"/>
                  </method>
                </class>
              </package>
            </report>
        """.trimIndent()

        val entries = JacocoXmlParser.parse(xml.byteInputStream())
        assertEquals(2, entries.size)
        assertEquals("com.example.Service", entries[0].className)
        assertEquals("compute", entries[0].methodName)
        assertEquals(0.8, entries[0].ratio, 0.0001)
        assertEquals("helper", entries[1].methodName)
        assertEquals(0.5, entries[1].ratio, 0.0001)
    }
}
