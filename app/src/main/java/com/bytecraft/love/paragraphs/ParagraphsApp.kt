package com.bytecraft.love.paragraphs

import android.app.Application
import com.bytecraft.love.paragraphs.data.ParagraphRepository

class ParagraphsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ParagraphRepository.preload(this)
    }
}
