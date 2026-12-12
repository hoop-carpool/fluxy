package com.hoopcarpool.viewmodel

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FluxyViewModelTest {

    data class ViewState(val data: String = "")
    enum class ViewEffects : SideEffect {
        EFFECT_1, EFFECT_2, EFFECT_3
    }
    data class NumberEffect(val number: Int) : SideEffect

    @Test
    fun `side effect emits after subscription`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val viewModel = FluxyViewModel<ViewState, ViewEffects>(ViewState(), dispatcher, dispatcher)
        val sideEffectList = mutableListOf<ViewEffects>()

        val job = viewModel.mainScope.launch {
            viewModel.sideEffectFlow.collect { sideEffectList.add(it) }
        }

        viewModel.run { ViewEffects.EFFECT_1.publish() }

        assertEquals(1, sideEffectList.size)
        job.cancel()
        viewModel.onCleared()
    }

    @Test
    fun `side effect emits before subscription`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val viewModel = FluxyViewModel<ViewState, ViewEffects>(ViewState(), dispatcher, dispatcher)
        val sideEffectList = mutableListOf<ViewEffects>()

        viewModel.run { ViewEffects.EFFECT_1.publish() }

        val job = viewModel.mainScope.launch {
            viewModel.sideEffectFlow.collect { sideEffectList.add(it) }
        }

        assertEquals(1, sideEffectList.size)
        assertEquals(ViewEffects.EFFECT_1, sideEffectList[0])
        job.cancel()
        viewModel.onCleared()
    }

    @Test
    fun `multiple side effect emits before subscription`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val viewModel = FluxyViewModel<ViewState, ViewEffects>(ViewState(), dispatcher, dispatcher)
        val sideEffectList = mutableListOf<ViewEffects>()

        viewModel.run {
            ViewEffects.EFFECT_1.publish()
            ViewEffects.EFFECT_2.publish()
        }

        val job = viewModel.mainScope.launch {
            viewModel.sideEffectFlow.collect { sideEffectList.add(it) }
        }

        assertEquals(2, sideEffectList.size)
        assertEquals(ViewEffects.EFFECT_1, sideEffectList[0])
        assertEquals(ViewEffects.EFFECT_2, sideEffectList[1])
        job.cancel()
        viewModel.onCleared()
    }

    @Test
    fun `side effects support multiple collectors`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val viewModel = FluxyViewModel<ViewState, ViewEffects>(ViewState(), dispatcher, dispatcher)
        val first = mutableListOf<ViewEffects>()
        val second = mutableListOf<ViewEffects>()

        val firstJob = viewModel.mainScope.launch {
            viewModel.sideEffectFlow.collect { first.add(it) }
        }
        val secondJob = viewModel.mainScope.launch {
            viewModel.sideEffectFlow.collect { second.add(it) }
        }

        viewModel.run { ViewEffects.EFFECT_1.publish() }

        assertEquals(1, first.size)
        assertEquals(1, second.size)
        assertEquals(ViewEffects.EFFECT_1, first[0])
        assertEquals(ViewEffects.EFFECT_1, second[0])
        firstJob.cancel()
        secondJob.cancel()
        viewModel.onCleared()
    }

    @Test
    fun `effect queue drops the oldest when full`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val viewModel = FluxyViewModel<ViewState, NumberEffect>(ViewState(), dispatcher, dispatcher)
        val sideEffectList = mutableListOf<NumberEffect>()

        repeat(100) { viewModel.publishSideEffect(NumberEffect(it)) }

        val job = viewModel.mainScope.launch {
            viewModel.sideEffectFlow.collect { sideEffectList.add(it) }
        }

        assertEquals(64, sideEffectList.size)
        assertEquals(NumberEffect(36), sideEffectList.first())
        assertEquals(NumberEffect(99), sideEffectList.last())
        job.cancel()
        viewModel.onCleared()
    }

    @Test
    fun `multiple side effect emits before and after subscription`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val viewModel = FluxyViewModel<ViewState, ViewEffects>(ViewState(), dispatcher, dispatcher)
        val sideEffectList = mutableListOf<ViewEffects>()

        viewModel.run {
            ViewEffects.EFFECT_1.publish()
            ViewEffects.EFFECT_2.publish()
        }

        val job = viewModel.mainScope.launch {
            viewModel.sideEffectFlow.collect { sideEffectList.add(it) }
        }

        assertEquals(2, sideEffectList.size)
        assertEquals(ViewEffects.EFFECT_1, sideEffectList[0])
        assertEquals(ViewEffects.EFFECT_2, sideEffectList[1])

        viewModel.run { ViewEffects.EFFECT_3.publish() }

        assertEquals(3, sideEffectList.size)
        assertEquals(ViewEffects.EFFECT_3, sideEffectList[2])

        viewModel.run { ViewEffects.EFFECT_1.publish() }

        assertEquals(4, sideEffectList.size)
        assertEquals(ViewEffects.EFFECT_1, sideEffectList[3])
        job.cancel()
        viewModel.onCleared()
    }
}
