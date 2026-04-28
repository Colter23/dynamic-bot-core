package top.colter.dynamic.task

//import kotlinx.coroutines.*
//import top.colter.dynamic.DynamicApplication
//import java.time.ZonedDateTime
//import kotlin.coroutines.CoroutineContext
//
//sealed class CronTasker(
//    private val taskerName: String? = null
//) : Tasker, CoroutineScope {
//    override val coroutineContext: CoroutineContext
//        get() = CoroutineName(taskerName ?: this::class.simpleName ?: "Tasker") +
//                SupervisorJob(DynamicApplication.coroutineContext.job)
//
//    private var job: Job? = null
//
//    abstract var cron: Cron
//
//    override fun start() {
//        job = launch(coroutineContext) {
//            try {
//                init()
//                while (isActive) {
//                    try {
//                        before()
//                        main()
//                        after()
//                    } catch (t: Throwable) {
//                        logger.error(this::class.simpleName + t)
//                        delay(120000L)
//                    }
//                    val interval = ExecutionTime.forCron(cron).timeToNextExecution(ZonedDateTime.now()).orElseThrow().toMillis()
//                    delay(interval)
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