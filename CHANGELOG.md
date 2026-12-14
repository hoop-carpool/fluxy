# Changelog

## 0.3.0

### Fixed

- A reducer that throws no longer leaves its store blocked.
- `dispatchStrict` releases its lock when an action throws.
- `SequenceBuilder.onFinally` runs on success, failure, exception and cancellation.
- `waitFor` returns the concluded state instead of the previous one.
- `performStateChange` reports whether the state changed.
- `mergeStates` uses `combine` and no longer re-reads stores after each emission.
- The interceptor chain cannot proceed after it is completed.
- Side effects support more than one collector and have a bounded queue.
- Logs hide action payloads by default.
- The sample app no longer logs passwords or tokens.

### Changed

- `FluxyStore` and `FluxyViewModel` accept the initial state in the constructor.
- `FluxyViewModel.stateFlow` is a read-only `StateFlow`.
- `FluxyViewModel.onCleared()` closes the side effects channel.
- `FluxyStore.dispatch` is internal. Use `Dispatcher.dispatch`.
- `FluxyStore.reducers` is internal.
- `StateMerger.storeAndMappers` is internal. Use `mergeStates` or `StateMerger.flow`.
- `Dispatcher.stores` can be configured only once.
- `Dispatcher.dispatchingStrict` was removed. Use `Dispatcher(strict = true)` or `dispatchStrict`.
- `flow(false)` emits only changes made after subscription.
- `onConcluded` and `waitFor` accept an optional timeout.
- Logs show action class names unless `Loggable` is implemented.

### Added

- `NoOpLogger`.
- `Loggable`.
- `Dispatcher` accepts a `logPayload` flag. When true, logs include action and state text.
- `observe`, `mergeStates` and `StateMerger.flow` accept an optional `context` to run the block on a chosen dispatcher.
- `viewmodel-android` module with `FluxyAndroidViewModel`.
- Regression tests for the fixed bugs.
- Lifecycle-aware state and effect collection in the sample app.
- Cancellation of the previous login when the user presses the button again.

### Build

- Kotlin 2.5.0.
- Coroutines 1.11.0.
- Gradle 9.8.1.
- Android Gradle Plugin 9.4.1 with built-in Kotlin.
- JDK 17.
- `compileSdk 37`, `compileSdkMinor 2`.
- `minSdk 23`.
- AndroidX appcompat 1.8.0, core-ktx 1.19.1, constraintlayout 2.2.2.
- Lifecycle 2.11.1 and activity 1.13.0.
- Timber 5.0.1.
- Removed `kotlin-stdlib-jdk7`, `android.enableJetifier`, `kotlinOptions`, `TestCoroutineDispatcher`, `RepeatRule` and `CoroutineTestRule`.

### Kept

- `AsyncAction`, `dispatchAsync` and `asyncReduce`. They remain experimental and use `runBlocking`.
- The `Result` name. It still clashes with `kotlin.Result`; a future major release may rename it.
