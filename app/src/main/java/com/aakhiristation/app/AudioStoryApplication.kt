package com.aakhiristation.app

import android.app.Application
import com.aakhiristation.app.data.PreferencesStore
import com.aakhiristation.app.data.StoryRepository

class AudioStoryApplication : Application() {
    lateinit var storyRepository: StoryRepository
        private set
    lateinit var preferencesStore: PreferencesStore
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesStore = PreferencesStore(this)
        storyRepository = StoryRepository(this)
    }
}
