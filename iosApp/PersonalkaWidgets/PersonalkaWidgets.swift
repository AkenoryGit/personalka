import SwiftUI
import WidgetKit

/// Виджеты «Персоналки» (шаги 5.10, 5.10а, 5.58): четыре обычных — «Сейчас» и «Месяц» есть и на экране блокировки — и
/// шесть ярких. Порядок здесь — порядок в списке виджетов iPhone.
@main
struct PersonalkaWidgets: WidgetBundle {
    var body: some Widget {
        LargeWidget()
        MoneyWidget()
        NowWidget()
        MonthWidget()
        PoolWidget()
        LaneWidget()
        TyulyaWidget()
        BonusWidget()
        DayWidget()
        PaydayWidget()
    }
}

/// Общее у всех: кадры приложения, поля рисуем сами. Имя и подпись — в списке виджетов.
@MainActor
private func widget(_ kind: Kind, _ name: String, _ about: String, _ sizes: [WidgetFamily]) -> some WidgetConfiguration {
    StaticConfiguration(kind: kind.id, provider: Provider(kind: kind)) { WidgetView(kind: kind, entry: $0) }
        .configurationDisplayName(name)
        .description(about)
        .supportedFamilies(sizes)
        .contentMarginsDisabled()
}

struct LargeWidget: Widget {
    var body: some WidgetConfiguration {
        widget(.large, "Деньги и расписание", "Деньги месяца, весь день лентой, кто сейчас и кто дальше", [.systemLarge])
    }
}

struct MoneyWidget: Widget {
    var body: some WidgetConfiguration {
        widget(.money, "Деньги", "Как растёт месяц и дойдёт ли до плана", [.systemMedium])
    }
}

struct NowWidget: Widget {
    var body: some WidgetConfiguration {
        widget(
            .now, "Сейчас", "Сколько осталось до конца тренировки и кто следующий. На экране блокировки имя скрыто, пока телефон заблокирован",
            [.systemSmall, .accessoryRectangular, .accessoryInline, .accessoryCircular]
        )
    }
}

struct MonthWidget: Widget {
    var body: some WidgetConfiguration {
        widget(
            .month, "Месяц", "Сумма месяца и календарь: заметнее день — больше заработано. На экране блокировки — сколько плана сделано",
            [.systemSmall, .accessoryCircular]
        )
    }
}

struct PoolWidget: Widget {
    var body: some WidgetConfiguration {
        widget(.pool, "Бассейн плана", "Вода поднимается к плану вместе с заработком месяца", [.systemMedium])
    }
}

struct LaneWidget: Widget {
    var body: some WidgetConfiguration {
        widget(.lane, "Дорожка", "Тюля плывёт вместе с идущей тренировкой", [.systemMedium])
    }
}

struct TyulyaWidget: Widget {
    var body: some WidgetConfiguration {
        widget(.tyulya, "Тюля", "Настроение дня: плывём, скоро, окно, отдыхаем", [.systemMedium])
    }
}

struct BonusWidget: Widget {
    var body: some WidgetConfiguration {
        widget(.bonus, "Бонус", "Сколько ПТ до следующей ступени", [.systemSmall])
    }
}

struct DayWidget: Widget {
    var body: some WidgetConfiguration {
        widget(.day, "День", "Заработок за сегодня, тренировки — точки на пути солнца", [.systemSmall])
    }
}

struct PaydayWidget: Widget {
    var body: some WidgetConfiguration {
        widget(.payday, "До получки", "Сколько дней до выплаты и сколько придёт", [.systemSmall])
    }
}
