// SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package com.alforjadigital.ultimatecalculator.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.alforjadigital.ultimatecalculator.data.HistoryStore
import com.alforjadigital.ultimatecalculator.data.SettingsStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** Where expressions are evaluated: never the main thread. */
@Qualifier
annotation class Evaluation

private val Context.settingsData by preferencesDataStore("settings")
private val Context.historyData by preferencesDataStore("history")

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun settings(@ApplicationContext context: Context) = SettingsStore(context.settingsData)

    @Provides
    @Singleton
    fun history(@ApplicationContext context: Context) = HistoryStore(context.historyData)

    @Provides
    @Evaluation
    fun evaluation(): CoroutineDispatcher = Dispatchers.Default
}
