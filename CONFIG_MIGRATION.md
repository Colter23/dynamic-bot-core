# 配置迁移使用说明

配置由 `ConfigService` / `PluginDataStore` 加载。加载已有 YAML 时，服务会先执行 `ConfigMigration`，再反序列化为配置对象，最后把新增字段的默认值补齐并原子写回。

## 什么时候需要写迁移

- 只新增字段：通常不需要写迁移。给 data class 字段设置默认值即可，加载旧配置后会自动回写新字段。
- 字段改名、移动、合并、删除：需要增加 `ConfigMigration`。
- 枚举值或字段值语义改变：需要增加 `ConfigMigration`，把旧值转换成新值。

## 放在哪里

- 主配置：追加到 `MainConfigForms.migrations`。
- 插件配置：在插件配置表单对象中维护 `migrations` 列表，并在加载时传入：

```kotlin
val config = context.configService.loadOrCreate(pluginId, MyConfigForm.migrations) {
    MyConfig()
}
```

不需要迁移的配置保持空列表即可。默认值补齐不依赖迁移列表。

## 写法规则

- 迁移必须幂等：重复执行不能反复改变配置。
- 新迁移追加到列表末尾；需要依赖前一个迁移结果时按顺序编写。
- 改名时用 `move(oldPath, newPath)`，它会在目标不存在时复制旧值，并删除旧字段。
- 删除废弃字段时用 `remove(path)`，避免严格反序列化因未知字段失败。
- 不要无条件 `set(path, value)`；除非确实需要每次加载都强制覆盖。
- `ConfigMigration.id` 只用于日志，不是版本号；当前不维护完整版本链。

## 示例

```kotlin
public val migrations: List<ConfigMigration> = listOf(
    ConfigMigration(
        id = "my-config-timeout-rename",
        description = "timeoutSeconds 改名为 requestTimeoutSeconds",
    ) {
        move("timeoutSeconds", "requestTimeoutSeconds")
    },
    ConfigMigration(
        id = "my-config-remove-legacy-token",
        description = "删除废弃 token 字段",
    ) {
        remove("legacyToken")
    },
)
```

如果旧字段不存在，这些操作不会修改文件。
