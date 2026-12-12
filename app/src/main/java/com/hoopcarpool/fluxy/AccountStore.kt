package com.hoopcarpool.fluxy

import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Created by Daniel S on 10/10/2020.
 */

data class LoadAccountAction(val username: String) : BaseAction
data class LoadAccountResultAction(val accountResult: Result<Account>) : BaseAction

/** Removes the logged account. */
object ClearAccountAction : BaseAction

data class AccountState(
    val accountResult: Result<Account> = Result.Empty()
)

class AccountStore : FluxyStore<AccountState>(AccountState()) {

    override fun init() {
        reduce<LoadAccountAction> {
            state.copy(accountResult = Result.Loading()).asNewState()
        }

        reduce<LoadAccountResultAction> {
            state.copy(accountResult = it.accountResult).asNewState()
        }

        reduce<ClearAccountAction> {
            state.copy(accountResult = Result.Empty()).asNewState()
        }
    }
}

open class AccountController {

    open suspend fun fetchAccount(username: String): Result<Account> {
        delay(1337) // Simulate an API call

        return if (Random.nextBoolean()) {
            Result.Success(Account("Kaladin", true))
        } else {
            Result.Failure(exception = Exception("No account for username = $username"))
        }
    }
}

data class Account(val name: String, val active: Boolean)
