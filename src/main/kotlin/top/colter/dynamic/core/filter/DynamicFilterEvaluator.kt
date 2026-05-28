package top.colter.dynamic.core.filter

import top.colter.dynamic.core.data.Dynamic
import top.colter.dynamic.core.data.DynamicAttachmentKind
import top.colter.dynamic.core.data.DynamicAudioAttachment
import top.colter.dynamic.core.data.DynamicCardAttachment
import top.colter.dynamic.core.data.DynamicElementType
import top.colter.dynamic.core.data.DynamicFileAttachment
import top.colter.dynamic.core.data.DynamicFilterMatcher
import top.colter.dynamic.core.data.DynamicFilterRule
import top.colter.dynamic.core.data.DynamicFilterRuleType
import top.colter.dynamic.core.data.DynamicImageAttachment
import top.colter.dynamic.core.data.DynamicPollAttachment
import top.colter.dynamic.core.data.DynamicTagAttachment
import top.colter.dynamic.core.data.DynamicUnknownAttachment
import top.colter.dynamic.core.data.DynamicVideoAttachment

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
            val key = "${item.platform.id}:${item.publisher.externalId}:${item.dynamicId}"
            if (!seenKeys.add(key)) return
            items += item
            item.references
                .mapNotNull { it.update }
                .forEach { reference -> visit(reference, depth + 1) }
        }

        visit(dynamic, 0)
        return items
    }

    private fun Dynamic.hasElement(element: DynamicElementType): Boolean {
        return when (element) {
            DynamicElementType.TEXT -> hasTextElement()
            DynamicElementType.IMAGE -> attachments.any { it.kind == DynamicAttachmentKind.IMAGE }
            DynamicElementType.VIDEO -> attachments.any { it.kind == DynamicAttachmentKind.VIDEO }
            DynamicElementType.AUDIO -> attachments.any { it.kind == DynamicAttachmentKind.AUDIO }
            DynamicElementType.CARD -> attachments.any { it.kind == DynamicAttachmentKind.CARD }
            DynamicElementType.POLL -> attachments.any { it.kind == DynamicAttachmentKind.POLL }
            DynamicElementType.TAG -> attachments.any { it.kind == DynamicAttachmentKind.TAG }
            DynamicElementType.FILE -> attachments.any { it.kind == DynamicAttachmentKind.FILE }
            DynamicElementType.ORIGIN -> references.isNotEmpty()
        }
    }

    private fun Dynamic.hasTextElement(): Boolean {
        return !title.isNullOrBlank() ||
            labels.any { label -> label.text.isNotBlank() } ||
            !content?.text.isNullOrBlank() ||
            content?.contentNodes.orEmpty().any { node -> node.text.isNotBlank() }
    }

    private fun Dynamic.filterableTextFields(): List<String> {
        val fields = mutableListOf<String>()
        title.addTo(fields)
        labels.forEach { label -> label.text.addTo(fields) }
        content?.text.addTo(fields)
        content?.contentNodes.orEmpty().forEach { node -> node.text.addTo(fields) }

        attachments.forEach { attachment ->
            when (attachment) {
                is DynamicImageAttachment -> attachment.images.forEach { image ->
                    image.badge.addTo(fields)
                    image.alt.addTo(fields)
                    image.image.alt.addTo(fields)
                }
                is DynamicVideoAttachment -> {
                    attachment.title.addTo(fields)
                    attachment.description.addTo(fields)
                    attachment.badge.addTo(fields)
                    attachment.metrics.forEach { metric -> metric.display.addTo(fields) }
                }
                is DynamicAudioAttachment -> attachment.title.addTo(fields)
                is DynamicCardAttachment -> attachment.addCardFieldsTo(fields)
                is DynamicPollAttachment -> {
                    attachment.title.addTo(fields)
                    attachment.options.forEach { option ->
                        option.text.addTo(fields)
                        option.displayVotes.addTo(fields)
                    }
                }
                is DynamicTagAttachment -> attachment.text.addTo(fields)
                is DynamicFileAttachment -> {
                    attachment.name.addTo(fields)
                    attachment.mimeType.addTo(fields)
                }
                is DynamicUnknownAttachment -> attachment.sourceType.addTo(fields)
            }
        }
        return fields
    }

    private fun DynamicCardAttachment.addCardFieldsTo(fields: MutableList<String>) {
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
