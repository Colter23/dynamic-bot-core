package top.colter.dynamic.core.table

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.ColumnType
import top.colter.dynamic.core.data.LazyImage

public class LazyImageColumnType : ColumnType<LazyImage>() {
    override fun sqlType(): String = "TEXT"
    override fun valueFromDB(value: Any): LazyImage {
        if (value is LazyImage) return value
        return lazyImageJson.decodeFromString(value.toString())
    }
    override fun valueToDB(value: LazyImage?): Any? = value?.let { lazyImageJson.encodeToString(it) }

    private companion object {
        val lazyImageJson: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
