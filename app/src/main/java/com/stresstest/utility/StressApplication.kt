package com.stresstest.utility

import android.app.Application
import com.stresstest.utility.data.repository.SessionRepository
import com.stresstest.utility.stress.StressEngine

class StressApplication : Application() {

    lateinit var stressEngine: StressEngine
        private set

    lateinit var sessionRepository: SessionRepository
        private set

    override fun onCreate() {
        super.onCreate()
        stressEngine = StressEngine(this)
        sessionRepository = SessionRepository(this)
        sessionRepository.pruneOldLogs(maxLogsToKeep = 20)
    }
}
