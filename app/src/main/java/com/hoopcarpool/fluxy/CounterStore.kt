package com.hoopcarpool.fluxy

/**
 * Action that increases the counter number.
 */
data class IncrementAction(val by: Int = 1) : BaseAction

data class CounterState(
    val number: Int = 0
)

/**
 * Store that holds a number. Several views can listen to it at the same time.
 */
class CounterStore : FluxyStore<CounterState>(CounterState()) {

    override fun init() {
        reduce<IncrementAction> {
            state.copy(number = state.number + it.by).asNewState()
        }
    }
}