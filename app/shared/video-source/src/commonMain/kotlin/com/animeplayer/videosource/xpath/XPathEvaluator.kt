package com.animeplayer.videosource.xpath

import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.select.Elements

/**
 * XPath 求值器
 *
 * 将 Kazumi 插件系统的 XPath 子集转换为 Jsoup CSS 选择器求值。
 * 支持：//tag, /tag, tag[n], [contains(@class,'x')], /@attr
 *
 * 不依赖 javax.xml.xpath（Android 不可用），也不依赖 Jaxen（有兼容性问题），
 * 直接基于 Jsoup CSS 引擎，稳定可靠。
 */
object XPathEvaluator {

    /**
     * 在文档中执行 XPath 查询
     */
    fun select(document: Document, xpath: String): Elements {
        if (xpath.isBlank()) return Elements()
        return document.select(convertXPathToCss(xpath))
    }

    /**
     * 在元素内执行 XPath 查询
     */
    fun select(element: Element, xpath: String): Elements {
        if (xpath.isBlank()) return Elements().apply { add(element) }
        return element.select(convertXPathToCss(xpath.removePrefix(".")))
    }

    /**
     * 提取属性值（当 XPath 以 /@xxx 结尾时）
     */
    fun extractAttribute(element: Element, xpath: String): String? {
        val match = Regex("""/@([\w-]+)$""").find(xpath) ?: return null
        val attrName = match.groupValues[1]
        val pathWithoutAttr = xpath.removeRange(match.range)
        val elements = if (pathWithoutAttr.isEmpty()) {
            Elements().apply { add(element) }
        } else {
            select(element, pathWithoutAttr)
        }
        return elements.firstOrNull()?.attr(attrName)?.takeIf { it.isNotEmpty() }
    }

    /**
     * 将 Kazumi XPath 子集转换为 Jsoup CSS 选择器
     */
    internal fun convertXPathToCss(xpath: String): String {
        if (xpath.isBlank()) return "*"

        val parts = splitXPathParts(xpath)
        val cssParts = mutableListOf<String>()

        for (part in parts) {
            // 去掉直接子元素标记 > ，统一处理匹配
            val cleaned = part.removePrefix("> ").trim()

            when {
                // 属性提取，跳过
                part.startsWith("@") -> continue
                // index[n] → tag:nth-of-type(n)
                cleaned.contains(Regex("""\[\d+\]$""")) -> {
                    val match = Regex("""^(\w+)\[(\d+)\]$""").find(cleaned) ?: continue
                    val prefix = if (part.startsWith("> ")) "> " else ""
                    cssParts.add("$prefix${match.groupValues[1]}:nth-of-type(${match.groupValues[2]})")
                }
                // contains(@attr,'val') 支持多个条件用 and 连接
                cleaned.contains("contains(@") -> {
                    val tagMatch = Regex("""^(\*|\w+)\[""").find(cleaned)
                    val tag = tagMatch?.groupValues?.getOrNull(1)?.let { if (it == "*") "" else it } ?: ""
                    // 提取所有 contains(@attr,'val') 条件
                    val conditions = Regex("""contains\(@(\w+)\s*,\s*'([^']+)'\)""").findAll(cleaned).toList()
                    if (conditions.isEmpty()) {
                        cssParts.add(part)
                        continue
                    }
                    val cssSelectors = conditions.map { cond ->
                        val attr = cond.groupValues[1]
                        val value = cond.groupValues[2]
                        if (attr == "class") ".$value" else "[$attr*=\"$value\"]"
                    }
                    cssParts.add("$tag${cssSelectors.joinToString("")}")
                }
                else -> {
                    cssParts.add(part)
                }
            }
        }

        return cssParts.joinToString(" ")
    }

    /**
     * 分割 XPath 为部分，保留分隔符信息
     */
    private fun splitXPathParts(xpath: String): List<String> {
        val normalized = xpath.trim()
        val parts = mutableListOf<String>()
        var i = 0
        while (i < normalized.length) {
            when {
                normalized[i] == '/' && i + 1 < normalized.length && normalized[i + 1] == '/' -> {
                    i += 2
                    val start = i
                    while (i < normalized.length && normalized[i] != '/') i++
                    val segment = normalized.substring(start, i)
                    if (segment.isNotBlank()) parts.add(segment)
                }
                normalized[i] == '/' -> {
                    i++
                    if (i < normalized.length && normalized[i] == '/') i++
                    val start = i
                    while (i < normalized.length && normalized[i] != '/') i++
                    val segment = normalized.substring(start, i)
                    // 直接子元素用 > 标记，但空格也能匹配到（只是不够精确）
                    // 为精确匹配，对非 // 的部分加 >
                    if (segment.isNotBlank() && !segment.startsWith("@")) {
                        parts.add(segment.let { if (parts.isNotEmpty()) "> $it" else it })
                    }
                }
                normalized[i] == '@' -> {
                    val start = i
                    while (i < normalized.length && normalized[i] != '/') i++
                    val attr = normalized.substring(start, i)
                    if (attr.isNotBlank()) parts.add(attr)
                }
                else -> {
                    val start = i
                    while (i < normalized.length && normalized[i] != '/') i++
                    val segment = normalized.substring(start, i)
                    if (segment.isNotBlank()) parts.add(segment)
                }
            }
        }
        return parts
    }
}
