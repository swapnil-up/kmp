package org.incrementalemom.di

import com.kmp.database.createSqlDriver
import com.kmp.preferences.Preferences
import com.kmp.preferences.createPreferences
import org.incrementalemom.db.ProudUtilityDatabase
import org.incrementalemom.timer.AlertPlayer
import org.incrementalemom.timer.AppTimerPreferences
import org.incrementalemom.timer.BackPressHandler
import org.incrementalemom.timer.DefaultAlertPlayer
import org.incrementalemom.timer.DefaultBackPressHandler
import org.incrementalemom.timer.FlowTimerViewModel
import org.incrementalemom.timer.SessionRepository
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<Preferences> { createPreferences("emom") }
    single { AppTimerPreferences(get()) }
    single<AlertPlayer> { DefaultAlertPlayer }
    single<BackPressHandler> { DefaultBackPressHandler }
    single {
        SessionRepository(createSqlDriver(ProudUtilityDatabase.Schema, "proudutility.db"))
    }
    viewModel { FlowTimerViewModel(get(), get(), get(), get()) }
}
