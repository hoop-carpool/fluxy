package com.hoopcarpool.viewmodel.android

import androidx.lifecycle.ViewModel
import com.hoopcarpool.viewmodel.FluxyViewModel
import com.hoopcarpool.viewmodel.SideEffect
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Android [ViewModel] that owns a [FluxyViewModel] and clears it with the lifecycle.
 *
 * Use [stateFlow] and [sideEffectFlow] from a lifecycle-aware collector.
 */
abstract class FluxyAndroidViewModel<VIEW_STATE, SIDE_EFFECT : SideEffect>(
    initialState: VIEW_STATE,
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val delegate = FluxyViewModel<VIEW_STATE, SIDE_EFFECT>(
        initialState = initialState,
        mainDispatcher = mainDispatcher,
        ioDispatcher = ioDispatcher
    )

    val stateFlow: StateFlow<VIEW_STATE> get() = delegate.stateFlow
    val sideEffectFlow: Flow<SIDE_EFFECT> get() = delegate.sideEffectFlow
    val viewModelScope: CoroutineScope get() = delegate.viewModelScope
    val mainScope: CoroutineScope get() = delegate.mainScope

    fun postState(state: VIEW_STATE) = delegate.postState(state)

    fun publishSideEffect(sideEffect: SIDE_EFFECT) = delegate.publishSideEffect(sideEffect)

    fun SIDE_EFFECT.publish() = delegate.publishSideEffect(this)

    override fun onCleared() {
        delegate.onCleared()
        super.onCleared()
    }
}
