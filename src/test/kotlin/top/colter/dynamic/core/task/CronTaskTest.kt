package top.colter.dynamic.core.task

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CronTaskTest {
    @Test
    fun validCronShouldCalculateNextRun() {
        val task = CronTask(id = "cron", cronExpr = "* * * * *")
        val millis = task.millisToNextRun()
        assertTrue(millis > 0)
    }

    @Test
    fun invalidCronShouldFail() {
        assertFailsWith<IllegalArgumentException> {
            CronTask(id = "bad-cron", cronExpr = "bad expression")
        }
    }
}
