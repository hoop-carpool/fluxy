package com.hoopcarpool.fluxy

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope

/**
 * Sample screen that simulates a session with a time to live (TTL).
 *
 * The session starts with 30 seconds and the countdown is run by the
 * [SessionController]. This screen only shows the time and, when the session
 * expires, sends the user back to the login screen.
 */
class SessionActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val accountName = loggedAccountName()

        // The controller starts the session and runs the countdown.
        DI.sessionController.start(lifecycleScope, accountName)

        setContent {
            MaterialTheme {
                SessionScreen(
                    accountName = accountName,
                    onExpired = {
                        // Go back to the login screen.
                        startActivity(Intent(this, LoginActivity::class.java))
                        finish()
                    }
                )
            }
        }
    }

    private fun loggedAccountName(): String {
        val result = DI.accountStore.state.accountResult
        return if (result is Result.Success) result.value.name else ""
    }
}

@Composable
fun SessionScreen(
    accountName: String,
    onExpired: () -> Unit
) {
    val state by DI.sessionStore.flow()
        .collectAsStateWithLifecycle(initialValue = DI.sessionStore.state)

    // Trigger expiry once, when the session stops being active.
    LaunchedEffect(state.active) {
        if (!state.active) {
            onExpired()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.session_title),
            fontSize = 20.sp
        )

        Text(
            text = accountName,
            fontSize = 18.sp,
            modifier = Modifier.padding(top = 24.dp)
        )

        Text(
            text = stringResource(R.string.session_time_left, state.remainingSeconds),
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 24.dp)
        )
    }
}
