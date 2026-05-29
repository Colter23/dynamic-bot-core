package top.colter.dynamic.core.repository

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonElement
import top.colter.dynamic.core.table.coreTableJson

private val metadataSerializer: KSerializer<Map<String, JsonElement>> =
    MapSerializer(String.serializer(), JsonElement.serializer())

internal fun encodeMetadata(value: Map<String, JsonElement>): String {
    return coreTableJson.encodeToString(metadataSerializer, value)
}

internal fun decodeMetadata(value: String): Map<String, JsonElement> {
    if (value.isBlank()) return emptyMap()
    return coreTableJson.decodeFromString(metadataSerializer, value)
}
