package com.hoopcarpool.fluxy

import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Created by Daniel S on 10/10/2020.
 */

data class LoginAction(val username: String, val password: String) : BaseAction, Loggable {
    override fun toLogString() = "LoginAction(username=$username)"
}

data class LoginResultAction(val loginResult: Result<String>) : BaseAction

data class LoginState(
    val loginResult: Result<String> = Result.Empty()
)

class LoginStore : FluxyStore<LoginState>(LoginState()) {

    override fun init() {
        reduce<LoginAction> {
            state.copy(loginResult = Result.Loading()).asNewState()
        }

        reduce<LoginResultAction> {
            state.copy(loginResult = it.loginResult).asNewState()
        }
    }
}

open class LoginController {

    open suspend fun doLogin(username: String, password: String): Result<String> {
        delay(1337) // Simulate an API call

        if (password.isBlank()) {
            return Result.Failure(exception = Exception("Password is required"))
        }

        return if (Random.nextBoolean()) {
            Result.Success("ASDFGHJKLQWERTYUIOP")
        } else {
            Result.Failure(exception = Exception("Invalid username = $username"))
        }
    }
}
