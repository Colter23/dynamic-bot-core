package top.colter.dynamic.task


//sealed class IntervalTasker(
//    private val taskerName: String? = null
//) : Tasker, CoroutineScope {
//    override val coroutineContext: CoroutineContext
//        get() = CoroutineName(taskerName ?: this::class.simpleName ?: "Tasker") +
//                SupervisorJob(BiliBiliDynamic.coroutineContext.job)
//
//    private var job: Job? = null
//
//    abstract var interval: Int
//    open val unitTime: Long = 1000
//
//    override fun start() {
//        job = launch(coroutineContext) {
//            try {
//                init()
//                if (interval == -1) {
//                    before()
//                    main()
//                    after()
//                } else {
//                    while (isActive) {
//                        try {
//                            before()
//                            main()
//                            after()
//                        } catch (t: Throwable) {
//                            logger.error(this::class.simpleName + t)
//                            delay(120000L)
//                        }
//                        delay(interval * unitTime)
//                    }
//                }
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