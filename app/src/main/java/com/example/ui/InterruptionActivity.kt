package com.example.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.data.db.ReelsBlockDatabase
import com.example.data.model.MotivationalMessage
import com.example.data.model.MotivationalMessages
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ReelsBlockRepository
import com.example.service.ReelsBlockerAccessibilityService
import com.example.ui.screens.InterruptionScreen
import com.example.ui.theme.ReelsBlockTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

class InterruptionActivity : ComponentActivity() {

    private lateinit var prefsRepository: UserPreferencesRepository
    private lateinit var blockRepository: ReelsBlockRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        prefsRepository = UserPreferencesRepository(applicationContext)
        val db = ReelsBlockDatabase.getInstance(applicationContext)
        blockRepository = ReelsBlockRepository(db.blockEventDao(), db.productivityEventDao())

        val initialMessageId = intent.getIntExtra(EXTRA_MESSAGE_ID, 0)
        val customText = intent.getStringExtra(EXTRA_CUSTOM_MESSAGE)
        val blockedSource = intent.getStringExtra(EXTRA_BLOCKED_SOURCE) ?: "Short-Form Video"
        val reasonTitle = intent.getStringExtra(EXTRA_REASON_TITLE) ?: "Study Mode Protection"
        val fromAppBlock = intent.getBooleanExtra(EXTRA_FROM_APP_BLOCK, true)

        setContent {
            val scope = rememberCoroutineScope()
            var currentMessage by remember {
                mutableStateOf(
                    if (!customText.isNullOrBlank()) {
                        MotivationalMessage(
                            id = initialMessageId,
                            bengaliText = customText,
                            supportingText = "Focus on your study goals • Hamja Edu"
                        )
                    } else {
                        MotivationalMessages.getById(initialMessageId)
                    }
                )
            }

            ReelsBlockTheme(themeMode = ThemeMode.DARK) {
                InterruptionScreen(
                    message = currentMessage,
                    blockedSource = blockedSource,
                    reasonTitle = reasonTitle,
                    onRotateMessage = {
                        scope.launch {
                            currentMessage = prefsRepository.pickAndSaveNextMotivationalMessage()
                            blockRepository.recordMotivationalMessageShown("interruption", reasonTitle)
                        }
                    },
                    onBackToStudy = {
                        scope.launch {
                            blockRepository.recordStudySessionMinutes(1, "Refocused Back to Study")
                        }
                        if (fromAppBlock) {
                            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                                addCategory(Intent.CATEGORY_HOME)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            startActivity(homeIntent)
                        }
                        finish()
                    },
                    onContinueLearning = {
                        if (fromAppBlock) {
                            ReelsBlockerAccessibilityService.grantTemporaryLearningGrace(10_000L)
                            scope.launch {
                                blockRepository.recordEducationalContentAllowed(
                                    appId = "learning_continue",
                                    categoryTitle = "Continued Learning"
                                )
                            }
                        }
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        private const val EXTRA_MESSAGE_ID = "extra_message_id"
        private const val EXTRA_BLOCKED_SOURCE = "extra_blocked_source"
        private const val EXTRA_REASON_TITLE = "extra_reason_title"
        private const val EXTRA_FROM_APP_BLOCK = "extra_from_app_block"
        private const val EXTRA_CUSTOM_MESSAGE = "extra_custom_message"

        fun createIntent(
            context: Context,
            messageId: Int,
            blockedSource: String,
            reasonTitle: String,
            fromAppBlock: Boolean = true,
            customMessageText: String? = null
        ): Intent {
            return Intent(context, InterruptionActivity::class.java).apply {
                putExtra(EXTRA_MESSAGE_ID, messageId)
                putExtra(EXTRA_BLOCKED_SOURCE, blockedSource)
                putExtra(EXTRA_REASON_TITLE, reasonTitle)
                putExtra(EXTRA_FROM_APP_BLOCK, fromAppBlock)
                if (!customMessageText.isNullOrBlank()) {
                    putExtra(EXTRA_CUSTOM_MESSAGE, customMessageText)
                }
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
        }
    }
}
