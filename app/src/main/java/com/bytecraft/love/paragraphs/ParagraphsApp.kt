package com.bytecraft.love.paragraphs

import android.app.Application
import com.bytecraft.love.paragraphs.data.ParagraphRepository
import com.bytecraft.love.paragraphs.push.PushSetup

class ParagraphsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ParagraphRepository.preload(this)
        PushSetup.init(this)
    }
}
