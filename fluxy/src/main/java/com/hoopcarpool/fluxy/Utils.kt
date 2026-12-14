package com.hoopcarpool.fluxy

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.system.measureTimeMillis
import kotlin.time.Duration

class StateMerger<R> {
    internal val storeAndMappers = ArrayList<Pair<FluxyStore<*>, () -> R>>()

    /** Add a new store + mapper. */
    fun <S : FluxyStore<U>, U : Any> merge(store: S, mapper: (U.() -> R)) {
        storeAndMappers.add(store to { store.state.mapper() })
    }
}

/**
 * Builder function for [StateMerger].
 */
fun <R> mergeStates(
    hotStart: Boolean = true,
    context: CoroutineContext = EmptyCoroutineContext,
    builder: StateMerger<R>.() -> Unit
): Flow<List<R>> {
    return StateMerger<R>().apply { builder() }.flow(hotStart, context)
}

/** Merge all stores + mappers into a single [Flow]. */
fun <R> StateMerger<R>.flow(
    hotStart: Boolean = true,
    context: CoroutineContext = EmptyCoroutineContext
): Flow<List<R>> {
    if (storeAndMappers.isEmpty()) return flowOf(emptyList<R>())

    val flows = storeAndMappers.map { (store, mapper) ->
        store.flow(hotStart).map { mapper() }
    }

    val combined = flows.drop(1).fold(
        initial = flows.first().map { listOf(it) }
    ) { accumulated, flow ->
        combine(accumulated, flow) { current, value -> current + value }
    }.distinctUntilChanged()

    return if (context == EmptyCoroutineContext) combined else combined.flowOn(context)
}

/** Extension util for init a list of [FluxyStore] */
fun Iterable<FluxyStore<*>>.initAll() {
    forEach {
        it.initTime = measureTimeMillis { it.init() }
    }
}

/**
 * Suspend current coroutine until the desired [Result] is in a concluded state.
 *
 * Notice that this doesnt use a hot subscription, this is intended only for async actions.
 */
suspend fun <S : Any, T : Result<*>> FluxyStore<S>.waitFor(
    timeout: Duration? = null,
    cb: (S) -> T
): S {
    return if (timeout == null) {
        flow(false).first { cb(it).hasConcluded() }
    } else {
        withTimeout(timeout) {
            flow(false).first { cb(it).hasConcluded() }
        }
    }
}
