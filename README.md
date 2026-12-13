# Fluxy

[![](https://jitpack.io/v/danielceinos/fluxy.svg)](https://jitpack.io/#danielceinos/fluxy)

Fluxy is a small Flux architecture implementation written in Kotlin.

<img src="readme/flow-diagram.png" height="480" />

## Why Flux?

- One direction for data.
- One source of truth.
- Reactive UI.

## Modules

| Module | What it does |
|---|---|
| `fluxy` | Core: actions, dispatcher, stores, reducers, flows and logging. |
| `viewmodel` | JVM state holder with a state flow and a side effects queue. |
| `viewmodel-android` | AndroidX `ViewModel` wrapper with lifecycle cleanup. |
| `timberlogger` | Optional `Logger` implementation with Timber. |

## Requirements

- JDK 17.
- Kotlin 2.5.0.
- Coroutines 1.11.0.
- Android `minSdk 23` for the Android modules.

## Install

```groovy
repositories {
    maven { url "https://jitpack.io" }
}

dependencies {
    implementation "com.github.danielceinos.fluxy:fluxy:0.3.3"

    // Android ViewModel integration
    implementation "com.github.danielceinos.fluxy:viewmodel-android:0.3.3"

    // Optional Timber logger
    implementation "com.github.danielceinos.fluxy:timberlogger:0.3.3"

    // Android needs the Main dispatcher
    implementation "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0"
}
```

## Core pieces

### State

An immutable data class:

```kotlin
data class MyState(val number: String = "")
```

### Action

A class that describes something that happened:

```kotlin
data class MyAction(val number: String) : BaseAction
```

### Reducer

A function that receives an action and the current state, and calculates the new state.
Reducers must be pure: no network, no database, no navigation.

### Store

A store holds a state and registers its reducers.

Pass the initial state to the constructor:

```kotlin
class MyStore : FluxyStore<MyState>(MyState()) {

    override fun init() {
        reduce<MyAction> {
            state.copy(number = it.number).asNewState()
        }
    }
}
```

The old constructor without arguments still works, but it uses reflection and is deprecated.

### Dispatcher

The dispatcher delivers each action to the stores that can handle it.

Configure the stores only once:

```kotlin
val dispatcher = Dispatcher()
val store = MyStore()

dispatcher.stores = listOf(store)
dispatcher.dispatch(MyAction("42"))
```

If several threads dispatch actions, use `dispatchStrict` or create the dispatcher with `strict = true`:

```kotlin
val dispatcher = Dispatcher(strict = true)
```

A dispatch is not atomic across stores. If one store throws, the previous stores may already have changed.
If you need all stores to update together, use strict dispatch and keep reducers safe.

### Flows

```kotlin
// Current value first, then every change.
store.flow(hotStart = true).collect { state -> /* ... */ }

// Only changes made after collection starts.
store.flow(hotStart = false).collect { state -> /* ... */ }
```

### Result

`Result` models an asynchronous operation:

```kotlin
Result.Empty()
Result.Loading()
Result.Success(value)
Result.Failure(exception)
```

Wait for a concluded result:

```kotlin
val result = store.onConcluded { it.loginResult }
```

`onConcluded` accepts an optional timeout:

```kotlin
val result = store.onConcluded(timeout = 5.seconds) { it.loginResult }
```

### SequenceBuilder

Run several asynchronous steps in order. `onFinally` always runs:

```kotlin
SequenceBuilder()
    .next(origin = { firstStep() })
    .next(origin = { secondStep() })
    .onFinally { showLoading(false) }
    .build()
```

## Android ViewModel

Use `FluxyAndroidViewModel` and collect with the activity lifecycle:

```kotlin
class MyViewModel : FluxyAndroidViewModel<MyViewState, MySideEffect>(MyViewState()) {
    fun load() {
        viewModelScope.launch {
            postState(MyViewState(loading = true))
            // do work
            postState(MyViewState(loading = false))
        }
    }
}
```

```kotlin
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        launch {
            viewModel.stateFlow.collect { state -> render(state) }
        }
        launch {
            viewModel.sideEffectFlow.collect { effect -> handle(effect) }
        }
    }
}
```

Side effects are queued before subscription. The queue has 64 slots and drops the oldest effect when it is full.

## Logging

By default, logs show the action class and the changed stores, not the payload.

Implement `Loggable` to choose what is safe to log:

```kotlin
data class LoginAction(val username: String, val password: String) : BaseAction, Loggable {
    override fun toLogString() = "LoginAction(username=$username)"
}
```

Use `NoOpLogger` in release builds if you do not want logs.

## Async API

`AsyncAction`, `dispatchAsync` and `asyncReduce` are experimental and still use `runBlocking`.
Do not call them on the main thread. Prefer doing asynchronous work in a use case or in the ViewModel.

## Migration

See [MIGRATION.md](MIGRATION.md) for the changes from `0.2.x` to `0.3.3`.

<!-- jitpack rebuild trigger -->
