package com.example.geelyvoiceassistant

import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService

class GeelyVoiceInteractionService : VoiceInteractionService()

class GeelyVoiceSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        return GeelyVoiceSession(this)
    }
}