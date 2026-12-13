package com.hoopcarpool.fluxy

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UtilsTest {

    @Test
    fun testMerge() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val storeOne = TestStoreOne()
        val storeTwo = TestStoreTwo()
        val dispatcher = Dispatcher(NoOpLogger()).apply {
            stores = listOf(storeOne, storeTwo)
        }

        val emittedItems = mutableListOf<Pair<String, String>>()

        val job = backgroundScope.launch(
            context = testDispatcher,
            start = CoroutineStart.UNDISPATCHED
        ) {
            mergeStates<String>(context = testDispatcher) {
                merge(storeOne) { content }
                merge(storeTwo) { content }
            }.take(10).collect {
                emittedItems += it[0] to it[1]
            }
        }

        dispatcher.dispatch(TestAction("1"))
        dispatcher.dispatch(TestTwoAction("2"))
        dispatcher.dispatch(TestAction("3"))
        dispatcher.dispatch(TestTwoAction("4"))
        dispatcher.dispatch(TestOneAction("5"))
        dispatcher.dispatch(TestAction("6"))

        withTimeout(1_000) { job.join() }

        assertEquals(10, emittedItems.size)
        assertEquals("initial" to "initial", emittedItems[0])
        assertEquals("1" to "initial", emittedItems[1])
        assertEquals("1" to "1", emittedItems[2])
        assertEquals("1" to "2", emittedItems[3])
        assertEquals("3" to "2", emittedItems[4])
        assertEquals("3" to "3", emittedItems[5])
        assertEquals("3" to "4", emittedItems[6])
        assertEquals("5" to "4", emittedItems[7])
        assertEquals("6" to "4", emittedItems[8])
        assertEquals("6" to "6", emittedItems[9])
    }
}
