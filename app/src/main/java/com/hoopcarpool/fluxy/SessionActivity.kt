package com.hoopcarpool.fluxy

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

/**
 * Sample screen that simulates a session with a time to live (TTL).
 *
 * The session starts with 30 seconds and the countdown is run by the
 * [SessionController]. This screen only shows the time and, when the session
 * expires, sends the user back to the login screen.
 */
class SessionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_session_example)

        val accountText = findViewById<TextView>(R.id.sessionAccount)
        val countdownText = findViewById<TextView>(R.id.sessionCountdown)
        accountText.text = loggedAccountName()

        // The controller starts the session and runs the countdown.
        DI.sessionController.start(lifecycleScope, loggedAccountName())

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                DI.sessionStore.flow().collect { state ->
                    countdownText.text =
                        getString(R.string.session_time_left, state.remainingSeconds)
                    if (!state.active) {
                        onSessionExpired()
                    }
                }
            }
        }
    }

    private fun loggedAccountName(): String {
        val result = DI.accountStore.state.accountResult
        return if (result is Result.Success) result.value.name else ""
    }

    private fun onSessionExpired() {
        // Go back to the login screen.
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}