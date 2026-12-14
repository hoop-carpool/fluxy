package com.hoopcarpool.fluxy

/**
 * Utility builder to handle sequential flow for on-shot operation
 */
class SequenceBuilder {

    private val decisionBlockList = mutableListOf<DecisionBlock<*>>()
    private var finallyBlock: () -> Unit = {}

    fun <T : Any> next(
        origin: suspend () -> ConcludedResult<T>,
        onSuccess: (ConcludedResult.Success<T>) -> Unit = {},
        onFailure: (ConcludedResult.Failure<T>) -> Unit = {},
        haltOnFailure: Boolean = true
    ): SequenceBuilder {
        decisionBlockList.add(DecisionBlock(origin, onSuccess, onFailure, haltOnFailure))
        return this
    }

    fun onFinally(block: () -> Unit): SequenceBuilder {
        finallyBlock = block
        return this
    }

    suspend fun build() {
        try {
            for (decisionBlock in decisionBlockList) {
                if (!decisionBlock.compute() && decisionBlock.haltOnFailure)
                    break
            }
        } finally {
            finallyBlock()
        }
    }

    private data class DecisionBlock<T : Any>(
        val origin: suspend () -> ConcludedResult<T>,
        val onSuccess: ((ConcludedResult.Success<T>) -> Unit)?,
        val onFailure: ((ConcludedResult.Failure<T>) -> Unit)?,
        val haltOnFailure: Boolean = true
    ) {

        suspend fun compute(): Boolean {
            return when (val result = origin()) {
                is ConcludedResult.Success -> {
                    onSuccess?.invoke(result)
                    true
                }
                is ConcludedResult.Failure -> {
                    onFailure?.invoke(result)
                    false
                }
            }
        }
    }
}
