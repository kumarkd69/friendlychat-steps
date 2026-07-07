package com.inputmapper

import android.app.Application
import com.inputmapper.data.ActionMappingRepository
import com.inputmapper.data.AppDatabase

/** Owns the process-wide database + repository so screens and the service share one instance. */
class InputMapperApplication : Application() {

    val repository: ActionMappingRepository by lazy {
        ActionMappingRepository(AppDatabase.getInstance(this).actionMappingDao())
    }
}
