package com.localscribe.di

import com.kmp.preferences.Preferences
import com.kmp.preferences.createPreferences
import com.localscribe.AndroidPlatformActions
import com.localscribe.PlatformActions
import com.localscribe.theme.AppPreferences
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val platformModule = module {
    single<PlatformActions> { AndroidPlatformActions(androidContext()) }
    single<Preferences> { createPreferences("localscribe") }
    single { AppPreferences(get()) }
}
