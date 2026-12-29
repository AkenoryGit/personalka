package com.akenory.personalka.domain.format

/** «ChatGPT и Claude» в «Ещё»: как подключить программу и что ей можно сказать. Названия кнопок — как на сайтах программ. */
object HelperFormat {
    const val TITLE = "ChatGPT и Claude"
    const val NOTE = "Расписание, дневники и зарплата — словами"

    const val ABOUT = "Скажите ChatGPT или Claude, что сделать, — изменения появятся здесь сами. Перед удалением и большими изменениями вас переспросят."

    const val ADDRESS = "Адрес подключения"
    const val COPY = "Скопировать адрес"
    const val COPIED = "Адрес скопирован"

    const val CLAUDE = "Claude"
    val CLAUDE_STEPS = listOf(
        "Откройте сайт claude.ai → «Settings» → «Connectors».",
        "Нажмите «Add» → «Add custom connector» и вставьте адрес.",
        "Нажмите «Connect» и войдите с почтой и паролем от «Персоналки».",
    )

    const val CHATGPT = "ChatGPT"
    val CHATGPT_STEPS = listOf(
        "Откройте сайт chatgpt.com в браузере — в приложении на телефоне подключить нельзя.",
        "«Плагины» (Plugins) → «+» → «Добавить пользовательский MCP-сервер» (Add custom MCP server).",
        "Вставьте адрес, вход — «OAuth», нажмите «Create as a plugin» и установите его.",
        "Войдите с почтой и паролем от «Персоналки».",
        "В новом чате наберите @ и выберите этот плагин.",
        "Менять данные ChatGPT разрешает не на всех тарифах.",
    )

    const val EXAMPLES = "Что можно сказать"
    val EXAMPLE_LINES = listOf(
        "«Перенеси Артёма с вторника на среду, 18:00»",
        "«Отметь, что сегодня в группе не было Ани»",
        "«Каким незаполненным тренировкам нужен дневник?»",
        "«Сколько я заработал в декабре?»",
        "«Внеси новые ставки из файла с 1 февраля»",
        "«Отмени последнее изменение»",
    )
}
