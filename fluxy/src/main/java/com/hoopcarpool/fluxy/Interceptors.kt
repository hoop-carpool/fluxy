package com.hoopcarpool.fluxy

interface FluxyInterceptor {
    fun intercept(chain: FluxyChain): List<StoresChanges>
}

/**
 * Log each action and the changes that it produced
 *
 * When [logPayload] is false, actions can hide their content by implementing [Loggable].
 */
class LogInterceptor(
    private val logger: Logger,
    private val logPayload: Boolean = false
) : FluxyInterceptor {

    @OptIn(FluxyPreview::class)
    override fun intercept(chain: FluxyChain): List<StoresChanges> {
        val action = chain.action
        val actionText = describe(action)

        if (action is AsyncAction) {
            logger.i(
                " \n" +
                    """ 
                ┌────────────────────────────────────────────
                │─> $actionText
                └────────────────────────────────────────────
                    """.trimIndent()
            )
        }

        val startTime = System.nanoTime()

        return try {
            val storesChangedList = chain.proceed()
            val totalTime = (System.nanoTime() - startTime) / 1_000_000

            val msg = buildString {
                appendLine(" \n┌────────────────────────────────────────────")
                appendLine("│─> $actionText [${totalTime}ms]")
                if (logPayload) appendLine("│   action = $action")
                storesChangedList.forEach { (store, state) ->
                    append("│   ${store.javaClass.simpleName}")
                    if (logPayload) append(" = $state")
                    appendLine()
                }
                append("└────────────────────────────────────────────")
            }

            logger.i(msg)
            storesChangedList
        } catch (throwable: Throwable) {
            logger.e("Action $actionText failed: ${throwable.message}")
            throw throwable
        }
    }

    private fun describe(action: BaseAction): String {
        val type = action::class.simpleName ?: action::class.java.name
        return when {
            logPayload -> "$type = $action"
            action is Loggable -> action.toLogString()
            else -> type
        }
    }
}

/**
 * Final chain Interceptor that dispatch the action to each [FluxyStore]
 *
 * Returns a list with the [StoresChanges] produced
 */
class StoreInterceptor(private val logger: Logger, private val stores: List<FluxyStore<*>>) : FluxyInterceptor {

    override fun intercept(chain: FluxyChain): List<StoresChanges> {
        val storesChanged = mutableListOf<StoresChanges>()
        stores.forEach { store ->
            if (store.canHandle(chain.action)) {
                val actionName = chain.action::class.simpleName ?: chain.action::class.java.name
                logger.d("Dispatching $actionName on ${store::class.java.name} ")
                val newState = store.dispatch(chain.action)
                if (newState != null) storesChanged.add(StoresChanges(store, newState))
            }
        }

        return storesChanged
    }
}
