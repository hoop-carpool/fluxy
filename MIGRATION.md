# Migration from 0.2.x to 0.3.0

## 1. Pass the initial state to stores

Before:

```kotlin
class MyStore : FluxyStore<MyState>() {
    // ...
}
```

After:

```kotlin
class MyStore : FluxyStore<MyState>(MyState()) {
    // ...
}
```

The old constructor still compiles but is deprecated. It uses reflection and will be removed in a future version.

## 2. Pass the initial state to view models

Before:

```kotlin
class MyViewModel : FluxyViewModel<MyState, MyEffect>() {
    // ...
}
```

After:

```kotlin
class MyViewModel : FluxyViewModel<MyState, MyEffect>(MyState()) {
    // ...
}
```

For Android, prefer the new module:

```kotlin
class MyViewModel : FluxyAndroidViewModel<MyState, MyEffect>(MyState()) {
    // ...
}
```

## 3. Use `postState` to change the state

`stateFlow` is now a read-only `StateFlow`.

Before:

```kotlin
viewModel.stateFlow.value = newState
```

After:

```kotlin
viewModel.postState(newState)
```

## 4. Do not call `store.dispatch`

`FluxyStore.dispatch` is internal now. Dispatch through the dispatcher:

```kotlin
dispatcher.dispatch(MyAction())
```

## 5. Configure stores only once

`Dispatcher.stores` can be assigned only once. Create a new dispatcher if you need a different set of stores.

## 6. Replace `dispatchingStrict`

Before:

```kotlin
dispatcher.dispatchingStrict = true
dispatcher.dispatch(action)
```

After:

```kotlin
val dispatcher = Dispatcher(strict = true)
```

Or call `dispatcher.dispatchStrict(action)` for one action.

## 7. Review `flow(false)` usage

`flow(false)` now emits only changes made after subscription. It no longer uses `drop(1)`.
If you need the current state, use `flow(true)` or `store.state`.

## 8. Review logs

Logs no longer include action payloads by default.
If an action contains safe data that you want to log, implement `Loggable`:

```kotlin
data class MyAction(val id: String, val secret: String) : BaseAction, Loggable {
    override fun toLogString() = "MyAction(id=$id)"
}
```

Use `NoOpLogger` in release builds if you do not want logs.

## 9. Side effects

`sideEffectFlow` supports multiple collectors and has a buffer of 64 effects.
When the buffer is full, the oldest effect is dropped.

Call `onCleared()` in the Android wrapper automatically when the ViewModel is cleared.
If you use the JVM `FluxyViewModel` directly, call `onCleared()` yourself.

## 10. Async API

`AsyncAction`, `dispatchAsync` and `asyncReduce` remain experimental.
They still use `runBlocking`. Do not call them on the main thread.

## 11. Build requirements

- JDK 17.
- Kotlin 2.5.0.
- Gradle 9.8.1.
- Android Gradle Plugin 9.4.1.
- `compileSdk 37` with `compileSdkMinor 2`.
- `minSdk 23`.
- Coroutines 1.11.0.

## 12. `StateMerger.storeAndMappers` is internal

`StateMerger.storeAndMappers` is now internal. Build merged flows with `mergeStates` or `StateMerger.flow` instead of reading the list directly.
