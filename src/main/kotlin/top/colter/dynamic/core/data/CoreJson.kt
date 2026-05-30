package top.colter.dynamic.core.data

import kotlinx.serialization.json.Json

public val coreJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    classDiscriminator = "type"
}
