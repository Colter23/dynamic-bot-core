package top.colter.dynamic.task

public interface Tasker {
    public companion object {
        public val taskers: List<Tasker> by lazy {
            Tasker::class.sealedSubclasses.flatMap { it.sealedSubclasses }.mapNotNull { it.objectInstance }
        }
        public fun startAll() {
            taskers.forEach { it.start() }
        }
        public fun cancelAll() {
            taskers.forEach { it.cancel() }
        }
    }

    public fun init() {}

    public fun before() {}
    public suspend fun main()
    public fun after() {}

    //    fun start(delay: Int): Boolean
    public fun start()
    public fun cancel()

}