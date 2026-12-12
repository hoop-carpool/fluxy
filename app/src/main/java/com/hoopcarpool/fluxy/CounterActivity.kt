package com.hoopcarpool.fluxy

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Sample screen that shows one number in two texts.
 *
 * Both texts listen to the same [CounterStore]. When the number changes,
 * both texts update at the same time.
 */
class CounterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_counter_example)

        val text1 = findViewById<TextView>(R.id.counterText1)
        val text2 = findViewById<TextView>(R.id.counterText2)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Increase the number every second.
                launch {
                    while (true) {
                        delay(1_000)
                        DI.dispatcher.dispatch(IncrementAction())
                    }
                }

                // First text listens to the store.
                launch {
                    DI.counterStore.flow().collect { state ->
                        text1.text = state.number.toString()
                    }
                }

                // Second text listens to the same store.
                launch {
                    DI.counterStore.flow().collect { state ->
                        text2.text = state.number.toString()
                    }
                }
            }
        }
    }
}