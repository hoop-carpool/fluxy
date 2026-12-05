package com.hoopcarpool.fluxy

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.withLock

/**
 * Call each store inside [stores] the action dispatched via [dispatch] or [dispatchAsync]
 *
 * @param strict when true, every [dispatch] runs under the same lock, one action at a time.
 * @param logPayload when true, logs include action and state text. Keep it false when the
 * action may contain secrets.
 */
class Dispatcher(
    private val logger: Logger = DefaultLogger(),
    private val strict: Boolean = false,
    private val logPayload: Boolean = false
) {

    private val dispatchLock = ReentrantReadWriteLock()
    private var initialized = false

    /**
     * List of [FluxyStore]s.
     *
     * It can be configured only once. Reassigning it would run [FluxyStore.init] twice and
     * duplicate every reducer.
     */
    var stores: List<FluxyStore<*>> = emptyList()
        set(value) {
            check(!initialized) { "Stores can only be configured once" }
            initialized = true
            field = value
            interceptors = listOf(
                LogInterceptor(logger, logPayload),
                StoreInterceptor(logger, value)
            )

            value.initAll()
            logInit()
        }

    private var interceptors = emptyList<FluxyInterceptor>()

    /**
     * Send the [action] to each store inside [stores]
     */
    fun dispatch(action: BaseAction) {
        if (strict) {
            dispatchStrict(action)
        } else {
            dispatchLock.readLock().withLock { proceed(action) }
        }
    }

    /**
     * Send the [action] to each store inside [stores]
     *
     * This method allows only one action to be dispatched at the same time.
     */
    fun dispatchStrict(action: BaseAction) {
        dispatchLock.writeLock().withLock { proceed(action) }
    }

    /**
     * Send the [action] to each store inside [stores]
     */
    @FluxyPreview
    suspend fun dispatchAsync(action: AsyncAction) {
        withContext(Dispatchers.IO) {
            proceed(action)
        }
    }

    private fun proceed(action: BaseAction): List<StoresChanges> {
        return RealFluxyChain(interceptors).proceed(action)
    }

    private fun logInit() {
        val storesLog = stores.joinToString("\n") {
            val stateLog = if (logPayload) " with state = ${it.state}" else ""
            "├-> ${it::class.java.simpleName}$stateLog in ${it.initTime}ms"
        }

        val msg = " \n" + """
            ══════════════════════════════════════════════════════════════
            
            
               ▄████████  ▄█       ███    █▄  ▀████    ▐████▀ ▄██   ▄   
              ███    ███ ███       ███    ███   ███▌   ████▀  ███   ██▄ 
              ███    █▀  ███       ███    ███    ███  ▐███    ███▄▄▄███ 
             ▄███▄▄▄     ███       ███    ███    ▀███▄███▀    ▀▀▀▀▀▀███ 
            ▀▀███▀▀▀     ███       ███    ███    ████▀██▄     ▄██   ███ 
              ███        ███       ███    ███   ▐███  ▀███    ███   ███ 
              ███        ███▌    ▄ ███    ███  ▄███     ███▄  ███   ███ 
              ███        █████▄▄██ ████████▀  ████       ███▄  ▀█████▀  
                         ▀
                         
            ══════════════════════════════════════════════════════════════
                        
            Dispatcher was initialized with this stores:
            
            ┌────────────────────────────────────────
            $storesLog
            └────────────────────────────────────────
    
            in case of emergency press: ▲,▲,▼,▼,◄,►,◄,►,(B),(A),[Start]
            
        """.trimIndent()

        logger.d(msg)
    }
}
