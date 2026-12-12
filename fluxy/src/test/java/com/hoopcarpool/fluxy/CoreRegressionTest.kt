package com.hoopcarpool.fluxy

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.milliseconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreRegressionTest {

    private data class FailingAction(val message: String) : BaseAction
    private data class RecoverAction(val content: String) : BaseAction

    private class FailingStore : FluxyStore<TestState>(TestState()) {
        override fun init() {
            reduce<FailingAction> { throw IllegalStateException(it.message) }
            reduce<RecoverAction> { state.copy(content = it.content).asNewState() }
        }
    }

    private data class SecretAction(val password: String) : BaseAction, Loggable {
        override fun toLogString() = "SecretAction(password=<hidden>)"
    }

    private class SecretStore : FluxyStore<TestState>(TestState()) {
        override fun init() {
            reduce<SecretAction> { state.copy(content = "secret handled").asNewState() }
        }
    }

    private data class AsyncState(val result: Result<String> = Result.Empty())
    private data class SetAsyncAction(val result: Result<String>) : BaseAction

    private class AsyncStore : FluxyStore<AsyncState>(AsyncState()) {
        override fun init() {
            reduce<SetAsyncAction> { state.copy(result = it.result).asNewState() }
        }
    }

    private class CapturingLogger : Logger {
        val messages = mutableListOf<String>()

        override fun v(msg: String) {
            messages += msg
        }

        override fun d(msg: String) {
            messages += msg
        }

        override fun i(msg: String) {
            messages += msg
        }

        override fun w(msg: String) {
            messages += msg
        }

        override fun e(msg: String) {
            messages += msg
        }
    }

    @Test
    fun `reducer exception does not poison store`() {
        val store = FailingStore()
        val dispatcher = Dispatcher(NoOpLogger())
        dispatcher.stores = listOf(store)

        assertThrows(IllegalStateException::class.java) {
            dispatcher.dispatch(FailingAction("boom"))
        }

        dispatcher.dispatch(RecoverAction("ok"))

        assertEquals("ok", store.state.content)
    }

    @Test
    fun `state change reports whether it changed`() {
        val store = FailingStore()
        val dispatcher = Dispatcher(NoOpLogger())
        dispatcher.stores = listOf(store)

        with(store) {
            assertFalse(state.asNewState())
            assertTrue(state.copy(content = "new").asNewState())
            assertFalse(state.asNewState())
        }
    }

    @Test
    fun `sequence finally runs when origin throws`() {
        var called = false

        assertThrows(IllegalStateException::class.java) {
            runBlocking {
                SequenceBuilder()
                    .next<String>(origin = { throw IllegalStateException("boom") })
                    .onFinally { called = true }
                    .build()
            }
        }

        assertTrue(called)
    }

    @Test
    fun `waitFor returns concluded state`() = runBlocking {
        val store = AsyncStore()
        val dispatcher = Dispatcher(NoOpLogger())
        dispatcher.stores = listOf(store)

        val result = async(start = CoroutineStart.UNDISPATCHED) {
            store.waitFor { it.result }
        }

        dispatcher.dispatch(SetAsyncAction(Result.Success("ok")))

        val state = withTimeout(1_000) { result.await() }
        assertEquals(Result.Success("ok"), state.result)
    }

    @Test
    fun `chain cannot proceed after completion`() {
        val chain = RealFluxyChain(
            listOf(
                object : FluxyInterceptor {
                    override fun intercept(chain: FluxyChain): List<StoresChanges> {
                        chain.proceed()
                        return chain.proceed()
                    }
                }
            )
        )

        assertThrows(IllegalStateException::class.java) {
            chain.proceed(RecoverAction("x"))
        }
    }

    @Test
    fun `logs hide secret payload by default`() {
        val logger = CapturingLogger()
        val store = SecretStore()
        val dispatcher = Dispatcher(logger)
        dispatcher.stores = listOf(store)

        dispatcher.dispatch(SecretAction("super-secret"))

        assertFalse(logger.messages.any { it.contains("super-secret") })
        assertTrue(logger.messages.any { it.contains("SecretAction(password=<hidden>)") })
    }

    @Test
    fun `stores can only be configured once`() {
        val dispatcher = Dispatcher(NoOpLogger())
        dispatcher.stores = listOf(FailingStore())

        assertThrows(IllegalStateException::class.java) {
            dispatcher.stores = listOf(FailingStore())
        }
    }

    @Test
    fun `dispatchStrict releases lock when reducer throws`() {
        val store = FailingStore()
        val dispatcher = Dispatcher(NoOpLogger(), strict = true)
        dispatcher.stores = listOf(store)

        assertThrows(IllegalStateException::class.java) {
            dispatcher.dispatchStrict(FailingAction("boom"))
        }

        // The write lock must be released, so the next dispatch still runs.
        dispatcher.dispatchStrict(RecoverAction("ok"))

        assertEquals("ok", store.state.content)
    }

    @Test
    fun `onConcluded times out when result never concludes`() {
        val store = AsyncStore()
        val dispatcher = Dispatcher(NoOpLogger())
        dispatcher.stores = listOf(store)

        assertThrows(TimeoutCancellationException::class.java) {
            runBlocking {
                store.onConcluded(timeout = 50.milliseconds) { it.result }
            }
        }
    }

    @Test
    fun `waitFor times out when result never concludes`() {
        val store = AsyncStore()
        val dispatcher = Dispatcher(NoOpLogger())
        dispatcher.stores = listOf(store)

        assertThrows(TimeoutCancellationException::class.java) {
            runBlocking {
                store.waitFor(timeout = 50.milliseconds) { it.result }
            }
        }
    }
}
