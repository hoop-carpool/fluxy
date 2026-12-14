package com.hoopcarpool.fluxy

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.lang.reflect.ParameterizedType
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.reflect.KClass
import kotlin.time.Duration

/**
 * Base store.
 *
 * Contains a [state]
 *
 * Subscribe to [BaseAction] via [reduce]
 */
abstract class FluxyStore<STATE : Any> {

    /**
     * Map that contains the reducers for each [BaseAction]
     */
    @PublishedApi
    internal val reducers: MutableMap<KClass<*>, (BaseAction) -> Unit> = mutableMapOf()

    private val stateFlow: MutableStateFlow<STATE>
    private val changes: MutableSharedFlow<STATE>

    /** Var por testing purposes  */
    var initTime: Long = 0

    constructor(initialState: STATE) {
        stateFlow = MutableStateFlow(initialState)
        changes = MutableSharedFlow(
            replay = 0,
            extraBufferCapacity = 64,
            onBufferOverflow = BufferOverflow.DROP_OLDEST
        )
    }

    @Deprecated(
        message = "Pass the initial state to the constructor. Reflection will be removed in a future version.",
        replaceWith = ReplaceWith("FluxyStore(initialState)")
    )
    constructor() {
        stateFlow = MutableStateFlow(createInitialState())
        changes = MutableSharedFlow(
            replay = 0,
            extraBufferCapacity = 64,
            onBufferOverflow = BufferOverflow.DROP_OLDEST
        )
    }

    val state: STATE
        get() = stateFlow.value

    /** Hook for write only property */
    var newState: STATE
        get() = throw UnsupportedOperationException("This is a write only property")
        set(value) {
            performStateChange(value)
        }

    /** Extension for setting a state as a new state */
    fun STATE.asNewState() = performStateChange(this)

    /**
     * Returns the state as a flow.
     *
     * If [hotStart] is true, emits the current [state].
     * If it is false, emits only changes made after the subscription.
     */
    fun flow(hotStart: Boolean = true): Flow<STATE> =
        if (hotStart) stateFlow else changes.asSharedFlow()

    abstract fun init()

    /**
     * Utility function that emits state changes in the given [context].
     */
    suspend inline fun observe(
        hotStart: Boolean = true,
        context: CoroutineContext = EmptyCoroutineContext,
        crossinline block: (STATE) -> Unit
    ) {
        flow(hotStart).collect {
            withContext(context) { block(it) }
        }
    }

    private fun performStateChange(newState: STATE): Boolean {
        val oldState = state
        if (oldState == newState) return false
        stateFlow.value = newState
        changes.tryEmit(newState)
        return true
    }

    @Suppress("UNCHECKED_CAST")
    private fun createInitialState(): STATE {
        val type = (javaClass.genericSuperclass as ParameterizedType).actualTypeArguments[0] as Class<STATE>
        try {
            val constructor = type.getDeclaredConstructor()
            constructor.isAccessible = true
            return constructor.newInstance()
        } catch (e: Exception) {
            throw RuntimeException(
                "Missing default no-args constructor for the state $type. " +
                    "Pass the initial state to the store constructor instead.",
                e
            )
        }
    }

    inline fun <reified A : BaseAction> reduce(noinline block: (A) -> Unit) {
        reducers.addNew(A::class, block)
    }

    @FluxyPreview
    inline fun <reified A : AsyncAction> asyncReduce(noinline block: suspend (A) -> Unit) {
        reducers.addNew(A::class) { t: A -> runBlocking { block(t) } }
    }

    /** Returns if the store has a reducer for a [BaseAction] */
    fun canHandle(action: BaseAction): Boolean = reducers.containsKey(action::class)

    /**
     * Execute the reducer for a given [BaseAction]
     *
     * There's only one reducer per [BaseAction] per [FluxyStore]
     */
    private var reducing = false
    internal fun dispatch(action: BaseAction): STATE? {
        return synchronized(this) {
            if (reducing) throw CyclicActionDispatchException(action, this)

            reducing = true
            try {
                val oldState = state
                reducers[action::class]?.invoke(action)

                if (oldState != state) state else null
            } finally {
                reducing = false
            }
        }
    }

    /**
     * Holder for reducers functions
     *
     * A reducer it's a function that given a [BaseAction] returns a [state]
     */
    @PublishedApi
    @Suppress("UNCHECKED_CAST")
    internal fun <T : BaseAction> MutableMap<KClass<*>, (BaseAction) -> Unit>.addNew(clazz: KClass<T>, cb: (T) -> Unit) {
        if (this[clazz] != null) throw DuplicateReducerException("$clazz")
        this[clazz] = cb as (BaseAction) -> Unit
    }

    /**
     * Suspend function until desirable [Result] is in a concluded state.
     *
     * @param timeout optional limit. If it expires, throws [kotlinx.coroutines.TimeoutCancellationException].
     */
    suspend fun <R> onConcluded(
        hotStart: Boolean = true,
        timeout: Duration? = null,
        select: (STATE) -> Result<R>
    ): ConcludedResult<R> {
        val result = if (timeout == null) {
            flow(hotStart).map { select(it) }.first { it.hasConcluded() }
        } else {
            withTimeout(timeout) {
                flow(hotStart).map { select(it) }.first { it.hasConcluded() }
            }
        }

        return result.conclude()!!
    }
}
