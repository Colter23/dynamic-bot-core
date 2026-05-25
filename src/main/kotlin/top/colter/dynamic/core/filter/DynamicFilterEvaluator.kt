package top.colter.dynamic.core.filter

import top.colter.dynamic.core.data.Dynamic
import top.colter.dynamic.core.data.DynamicElementType
import top.colter.dynamic.core.data.DynamicFilterMatcher
import top.colter.dynamic.core.data.DynamicFilterRule
import top.colter.dynamic.core.data.DynamicFilterRuleType
import top.colter.dynamic.core.data.DynamicMediaCard

public object DynamicFilterEvaluator {
    public fun isBlocked(dynamic: Dynamic, rules: Iterable<DynamicFilterRule>): Boolean {
        return rules.any { rule -> rule.enabled && matches(dynamic, rule) }
    }

    public fun matches(dynamic: Dynamic, rule: DynamicFilterRule): Boolean {
        if (!rule.enabled) return false
        return when (rule.ruleType) {
            DynamicFilterRuleType.ELEMENT -> matchesElement(dynamic, rule)
            DynamicFilterRuleType.CONTENT -> matchesContent(dynamic, rule)
        }
    }

    private fun matchesElement(dynamic: Dynamic, rule: DynamicFilterRule): Boolean {
        if (rule.matcher != DynamicFilterMatcher.HAS_ELEMENT) return false
        val element = runCatching { DynamicElementType.valueOf(rule.value.uppercase()) }.getOrNull() ?: return false
        return collectDynamicTree(dynamic).any { item -> item.hasElement(element) }
    }

    private fun matchesContent(dynamic: Dynamic, rule: DynamicFilterRule): Boolean {
        val fields = collectDynamicTree(dynamic).flatMap { item -> item.filterableTextFields() }
        if (fields.isEmpty()) return false

        return when (rule.matcher) {
            DynamicFilterMatcher.KEYWORD -> fields.any { field -> field.contains(rule.value, ignoreCase = true) }
            DynamicFilterMatcher.REGEX -> runCatching {
                val regex = Regex(rule.value)
                fields.any { field -> regex.containsMatchIn(field) }
            }.getOrDefault(false)
            DynamicFilterMatcher.HAS_ELEMENT -> false
        }
    }

    private fun collectDynamicTree(dynamic: Dynamic): List<Dynamic> {
        val items = mutableListOf<Dynamic>()
        val seenKeys = mutableSetOf<String>()

        fun visit(item: Dynamic, depth: Int) {
            if (depth > MAX_ORIGIN_DEPTH) return
            val key = "${item.platform.id}:${item.publisher.id}:${item.dynamicId}"
            if (!seenKeys.add(key)) return
            items += item
            item.origin?.let { origin -> visit(origin, depth + 1) }
        }

        visit(dynamic, 0)
        return items
    }

    private fun Dynamic.hasElement(element: DynamicElementType): Boolean {
        val media = media
        return when (element) {
            DynamicElementType.TEXT -> hasTextElement()
            DynamicElementType.IMAGE -> !media?.pics.isNullOrEmpty()
            DynamicElementType.VIDEO -> media?.video != null
            DynamicElementType.CARD -> media?.card != null || media?.smallCard != null || media?.miniCard != null
            DynamicElementType.ORIGIN -> origin != null
        }
    }

    private fun Dynamic.hasTextElement(): Boolean {
        return !title.isNullOrBlank() ||
            !notice.isNullOrBlank() ||
            !content?.text.isNullOrBlank() ||
            content?.contentNodes.orEmpty().any { node -> node.text.isNotBlank() }
    }

    private fun Dynamic.filterableTextFields(): List<String> {
        val fields = mutableListOf<String>()
        title.addTo(fields)
        notice.addTo(fields)
        content?.text.addTo(fields)
        content?.contentNodes.orEmpty().forEach { node -> node.text.addTo(fields) }

        media?.video?.title.addTo(fields)
        media?.video?.description.addTo(fields)
        media?.card.addCardFieldsTo(fields)
        media?.smallCard.addCardFieldsTo(fields)
        media?.miniCard.addCardFieldsTo(fields)
        return fields
    }

    private fun DynamicMediaCard?.addCardFieldsTo(fields: MutableList<String>) {
        if (this == null) return
        title.addTo(fields)
        description.addTo(fields)
        badge.addTo(fields)
        info.addTo(fields)
    }

    private fun String?.addTo(fields: MutableList<String>) {
        val value = this?.trim()?.takeIf { it.isNotBlank() } ?: return
        fields += value
    }

    private const val MAX_ORIGIN_DEPTH: Int = 16
}
