package com.hoopcarpool.fluxy

import com.hoopcarpool.timberlogger.TimberLogger
import timber.log.Timber

/**
 * Created by Daniel S on 10/10/2020.
 */
class DI {
    companion object {
        var dispatcher: Dispatcher
        var loginController: LoginController
        var loginStore: LoginStore

        var accountController: AccountController
        var accountStore: AccountStore

        var counterStore: CounterStore

        init {
            if (BuildConfig.DEBUG) {
                Timber.plant(Timber.DebugTree())
            }

            dispatcher = Dispatcher(TimberLogger(), strict = true)

            loginController = LoginController()
            loginStore = LoginStore()

            accountController = AccountController()
            accountStore = AccountStore()

            counterStore = CounterStore()

            dispatcher.stores = listOf(loginStore, accountStore, counterStore)
        }
    }
}
