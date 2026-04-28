package top.colter.dynamic.core.plugin

public interface Plugin {
    /**
     * 初始化插件
     */
    public fun init()

    /**
     * 启动插件功能
     */
    public fun start()

    /**
     * 停止插件功能
     */
    public fun stop()

    /**
     * 清理插件资源
     */
    public fun cleanup()

}