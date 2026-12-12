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

        var sessionStore: SessionStore

        var sessionController: SessionController

        init {
            if (BuildConfig.DEBUG) {
                Timber.plant(Timber.DebugTree())
            }

            dispatcher = Dispatcher(TimberLogger(), strict = true, logPayload = true)

            loginController = LoginController()
            loginStore = LoginStore()

            accountController = AccountController()
            accountStore = AccountStore()

            sessionStore = SessionStore()
            sessionController = SessionController(dispatcher, sessionStore)

            dispatcher.stores = listOf(loginStore, accountStore, sessionStore)
        }
    }
}
