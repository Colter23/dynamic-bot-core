package top.colter.dynamic.core.table

import org.jetbrains.exposed.v1.core.ColumnType
import top.colter.dynamic.core.data.LazyImage

public class LazyImageColumnType: ColumnType<LazyImage>() {
    override fun sqlType(): String = "VARCHAR(255)"
    override fun valueFromDB(value: Any): LazyImage = LazyImage(value.toString())
    override fun valueToDB(value: LazyImage?): Any? = value?.uri
}
