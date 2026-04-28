package top.colter.dynamic.task

//sealed class OneTasker(
//    private val taskerName: String? = null
//
//) : Tasker, CoroutineScope {
//    override val coroutineContext: CoroutineContext
//        get() = CoroutineName(taskerName ?: this::class.simpleName ?: "Tasker") +
//                SupervisorJob(BiliBiliDynamic.coroutineContext.job)
//
//    private var job: Job? = null
//
//    override fun start() {
//        job = launch(coroutineContext) {
//            try {
//                init()
//                before()
//                main()
//                after()
//                if (!isActive) logger.error("${this::class.simpleName} 已停止工作!")
//            }catch (t: Throwable) {
//                logger.error("${this::class.simpleName} 初始化失败! $t")
//            }
//        }
//    }
//
//    override fun cancel() {
//        job?.cancel()
//        coroutineContext.cancelChildren()
//    }
//}
