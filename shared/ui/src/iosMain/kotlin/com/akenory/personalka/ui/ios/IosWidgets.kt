package com.akenory.personalka.ui.ios

import com.akenory.personalka.domain.ClubTime
import com.akenory.personalka.domain.widget.WidgetDay
import com.akenory.personalka.ui.shell.systemMillis
import com.akenory.personalka.ui.widget.WidgetFrames
import com.akenory.personalka.ui.widget.WidgetSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import platform.Foundation.NSUserDefaults

/**
 * Виджеты iPhone (шаги 5.10 и 5.58). iPhone не будит приложение по будильнику, поэтому приложение заранее готовит
 * кадры на сегодня и два следующих дня ([WidgetFrames]): в каждом — то, что виджет покажет с этой минуты. Кадры лежат в
 * общей папке приложения и виджета (App Group [GROUP]), после записи Swift просит систему перерисовать виджеты
 * ([reload]).
 */
object IosWidgets {
    const val GROUP = "group.com.akenory.personalka"
    const val KEY = "widget.timeline"

    /** Swift: `WidgetCenter.shared.reloadAllTimelines()` — WidgetKit из Kotlin не виден. */
    var reload: (() -> Unit)? = null

    private var started = false
    private var last: String? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    fun start(scope: CoroutineScope) {
        if (started) return
        started = true
        val dates = flow {
            while (true) {
                emit(ClubTime.today(systemMillis()))
                delay(60_000L)
            }
        }.distinctUntilChanged()
        scope.launch {
            // Счётчика дел на iPhone в виджете нет: его считает экран «Главной», а часов на iPhone нет.
            dates.flatMapLatest { WidgetSource.day(IosApp.calendar, IosApp.settings, it, flowOf(0), IosApp.privacy.hidden) }.collect { write(it) }
        }
    }

    private var lastDay: WidgetDay? = null

    /** Приложение снова на экране: кадры с этой минуты заново — прошедшие уже не нужны. */
    fun refresh() {
        lastDay?.let {
            last = null
            write(it)
        }
    }

    private fun write(day: WidgetDay) {
        lastDay = day
        val now = ClubTime.now(systemMillis())
        val text = WidgetFrames.json(day, now)
        if (text == last) return
        last = text
        NSUserDefaults(suiteName = GROUP).setObject(text, forKey = KEY)
        reload?.invoke()
    }
}
