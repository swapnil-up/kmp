package com.kmp.grep.di

import com.kmp.grep.search.SearchEngine
import com.kmp.grep.search.providers.AndroidAppSearchProvider
import com.kmp.grep.search.providers.AndroidContactSearchProvider
import com.kmp.grep.search.providers.CalculatorProvider
import com.kmp.grep.search.providers.WebSearchProvider
import org.koin.dsl.module

val commonModule = module {
    single { CalculatorProvider() }
    single { WebSearchProvider() }
}

val androidModule = module {
    single { get<android.content.Context>().contentResolver }
    single { AndroidContactSearchProvider(contentResolver = get()) }
    single { AndroidAppSearchProvider(context = get()) }
    single {
        SearchEngine(
            listOf(
                get<AndroidContactSearchProvider>(),
                get<AndroidAppSearchProvider>(),
                get<CalculatorProvider>(),
                get<WebSearchProvider>(),
            )
        )
    }
}
