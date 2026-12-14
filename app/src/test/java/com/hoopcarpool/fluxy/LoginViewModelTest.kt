package com.hoopcarpool.fluxy

import com.hoopcarpool.fluxy.LoginViewModel.LoginSideEffect
import com.hoopcarpool.fluxy.LoginViewModel.LoginSideEffect.GoHome
import com.hoopcarpool.fluxy.LoginViewModel.LoginSideEffect.LoginError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private class FakeLoginController(
        private val result: Result<String>
    ) : LoginController() {
        var calls = 0

        override suspend fun doLogin(username: String, password: String): Result<String> {
            calls++
            return result
        }
    }

    private class FakeAccountController(
        private val result: Result<Account>
    ) : AccountController() {
        override suspend fun fetchAccount(username: String): Result<Account> = result
    }

    @Test
    fun `double tap starts only one login`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val fluxyDispatcher = Dispatcher(NoOpLogger())
        val loginStore = LoginStore()
        val accountStore = AccountStore()
        fluxyDispatcher.stores = listOf(loginStore, accountStore)

        val loginController = FakeLoginController(Result.Success("token"))
        val accountController = FakeAccountController(Result.Success(Account("Kaladin", true)))
        val viewModel = LoginViewModel(
            dispatcher = fluxyDispatcher,
            loginStore = loginStore,
            accountStore = accountStore,
            loginController = loginController,
            accountController = accountController,
            mainDispatcher = testDispatcher,
            ioDispatcher = testDispatcher
        )

        val effects = mutableListOf<LoginSideEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.sideEffectFlow.collect { effects += it }
        }

        viewModel.doLogin("user", "password")
        viewModel.doLogin("user", "password")

        advanceUntilIdle()

        assertEquals(1, loginController.calls)
        assertEquals(1, effects.filterIsInstance<GoHome>().size)
        assertFalse(viewModel.stateFlow.value.loading)
    }

    @Test
    fun `failed login resets loading and publishes error`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val fluxyDispatcher = Dispatcher(NoOpLogger())
        val loginStore = LoginStore()
        val accountStore = AccountStore()
        fluxyDispatcher.stores = listOf(loginStore, accountStore)

        val loginController = FakeLoginController(Result.Failure(Exception("bad credentials")))
        val accountController = FakeAccountController(Result.Success(Account("Kaladin", true)))
        val viewModel = LoginViewModel(
            dispatcher = fluxyDispatcher,
            loginStore = loginStore,
            accountStore = accountStore,
            loginController = loginController,
            accountController = accountController,
            mainDispatcher = testDispatcher,
            ioDispatcher = testDispatcher
        )

        val effects = mutableListOf<LoginSideEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.sideEffectFlow.collect { effects += it }
        }

        viewModel.doLogin("user", "wrong")

        advanceUntilIdle()

        assertEquals(1, effects.filterIsInstance<LoginError>().size)
        assertFalse(viewModel.stateFlow.value.loading)
    }
}
