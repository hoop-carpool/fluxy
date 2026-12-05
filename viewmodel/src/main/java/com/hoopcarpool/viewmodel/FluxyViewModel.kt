package com.hoopcarpool.viewmodel

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import java.lang.reflect.ParameterizedType

/**
 * Base class to model a view model that holds a state and a side effects channel.
 *
 * Effects are queued before subscription. If nobody collects them, the oldest ones are dropped
 * after the buffer is full.
 */
open class FluxyViewModel<VIEW_STATE, SIDE_EFFECT : SideEffect> {

    private val job: Job = SupervisorJob()

    private val sideEffectChannel: Channel<SIDE_EFFECT>
    private val _stateFlow: MutableStateFlow<VIEW_STATE>

    val viewModelScope: CoroutineScope
    val mainScope: CoroutineScope
    val sideEffectFlow: Flow<SIDE_EFFECT>
    val stateFlow: StateFlow<VIEW_STATE> get() = _stateFlow

    constructor(
        initialState: VIEW_STATE,
        mainDispatcher: CoroutineDispatcher = Dispatchers.Default,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ) {
        _stateFlow = MutableStateFlow(initialState)
        sideEffectChannel = Channel(
            capacity = 64,
            onBufferOverflow = BufferOverflow.DROP_OLDEST
        )
        sideEffectFlow = sideEffectChannel.receiveAsFlow()
        viewModelScope = CoroutineScope(job + ioDispatcher)
        mainScope = CoroutineScope(job + mainDispatcher)
    }

    @Deprecated(
        message = "Pass the initial state to the constructor. Reflection will be removed in a future version.",
        replaceWith = ReplaceWith("FluxyViewModel(initialState)")
    )
    constructor() {
        _stateFlow = MutableStateFlow(createInitialState())
        sideEffectChannel = Channel(
            capacity = 64,
            onBufferOverflow = BufferOverflow.DROP_OLDEST
        )
        sideEffectFlow = sideEffectChannel.receiveAsFlow()
        viewModelScope = CoroutineScope(job + Dispatchers.IO)
        mainScope = CoroutineScope(job + Dispatchers.Default)
    }

    fun publishSideEffect(sideEffect: SIDE_EFFECT) {
        sideEffectChannel.trySend(sideEffect)
    }

    fun SIDE_EFFECT.publish() {
        publishSideEffect(this)
    }

    fun postState(state: VIEW_STATE) {
        _stateFlow.value = state
    }

    /**
     * Cancel pending work and close the effects channel.
     *
     * It is safe to call this method more than once.
     */
    open fun onCleared() {
        job.cancel()
        sideEffectChannel.close()
    }

    @Suppress("UNCHECKED_CAST")
    private fun createInitialState(): VIEW_STATE {
        val type = (javaClass.genericSuperclass as ParameterizedType).actualTypeArguments[0] as Class<VIEW_STATE>
        try {
            val constructor = type.getDeclaredConstructor()
            constructor.isAccessible = true
            return constructor.newInstance()
        } catch (e: Exception) {
            throw RuntimeException(
                "Missing default no-args constructor for the state $type. " +
                    "Pass the initial state to the view model constructor instead.",
                e
            )
        }
    }
}

interface SideEffect
