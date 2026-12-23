package io.github.mikedabike1.kcrap

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Parses JaCoCo XML coverage reports into method-level coverage entries.
 */
object JacocoXmlParser {
    fun parse(path: Path): List<CoverageEntry> =
        Files.newInputStream(path).use { parse(it) }

    fun parse(input: InputStream): List<CoverageEntry> {
        val factory = DocumentBuilderFactory.newInstance().apply {
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
            isXIncludeAware = false
            isExpandEntityReferences = false
        }
        val doc = factory.newDocumentBuilder().parse(input)
        val packages = doc.getElementsByTagName("package")
        val entries = mutableListOf<CoverageEntry>()

        for (i in 0 until packages.length) {
            val pkg = packages.item(i) as? Element ?: continue
            val classes = pkg.getElementsByTagName("class")
            for (j in 0 until classes.length) {
                val cls = classes.item(j) as? Element ?: continue
                val className = cls.getAttribute("name").replace('/', '.')
                val methods = cls.childElements("method")
                for (method in methods) {
                    val methodName = method.getAttribute("name")
                    val counter = method.findPreferredCounter() ?: continue
                    val missed = counter.getAttribute("missed").toIntOrNull() ?: continue
                    val covered = counter.getAttribute("covered").toIntOrNull() ?: continue
                    entries.add(
                        CoverageEntry(
                            className = className,
                            methodName = methodName,
                            covered = covered,
                            missed = missed,
                        ),
                    )
                }
            }
        }
        return entries
    }

    private fun Element.findPreferredCounter(): Element? {
        val counters = childElements("counter")
        return counters.firstOrNull { it.getAttribute("type") == "LINE" }
            ?: counters.firstOrNull { it.getAttribute("type") == "BRANCH" }
            ?: counters.firstOrNull { it.getAttribute("type") == "INSTRUCTION" }
    }

    private fun Element.childElements(tagName: String): List<Element> {
        val children = childNodes
        val result = mutableListOf<Element>()
        for (i in 0 until children.length) {
            val node = children.item(i)
            if (node.nodeType == Node.ELEMENT_NODE && node.nodeName == tagName) {
                result.add(node as Element)
            }
        }
        return result
    }
}
