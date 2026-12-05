package com.hoopcarpool.fluxy

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.hoopcarpool.fluxy.LoginViewModel.LoginSideEffect.GoHome
import com.hoopcarpool.fluxy.LoginViewModel.LoginSideEffect.LoginError
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private val viewModel: LoginViewModel by viewModels {
        LoginViewModel.factory(
            dispatcher = DI.dispatcher,
            loginStore = DI.loginStore,
            accountStore = DI.accountStore,
            loginController = DI.loginController,
            accountController = DI.accountController
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login_example)

        setup()
    }

    private fun setup() {
        findViewById<Button>(R.id.doLogin).setOnClickListener {
            val username = findViewById<EditText>(R.id.username_edit_text).text.toString()
            val password = findViewById<EditText>(R.id.password_edit_text).text.toString()
            viewModel.doLogin(username, password)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.stateFlow.collect { state ->
                        findViewById<View>(R.id.progressBar).visibility =
                            if (state.loading) View.VISIBLE else View.GONE
                    }
                }

                launch {
                    viewModel.sideEffectFlow.collect { sideEffect ->
                        when (sideEffect) {
                            is GoHome -> Toast.makeText(
                                applicationContext,
                                "Success!! Navigating to home...",
                                Toast.LENGTH_SHORT
                            ).show()

                            is LoginError -> Toast.makeText(
                                applicationContext,
                                "An error has occurred: ${sideEffect.exception}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }
    }
}
