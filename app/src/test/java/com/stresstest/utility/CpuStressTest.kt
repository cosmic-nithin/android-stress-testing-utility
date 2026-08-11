package com.stresstest.utility

import com.stresstest.utility.data.model.CpuConfig
import com.stresstest.utility.stress.CpuStressModule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CpuStressTest {

    @Test
    fun testCpuStressModuleStartAndStop() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val cpuModule = CpuStressModule()

        val config = CpuConfig(threadCount = 2, dutyCyclePct = 80)
        cpuModule.start(config, testScope)
        
        // Ensure no exception thrown on stop
        cpuModule.stop()
        assertTrue(true)
    }
}
