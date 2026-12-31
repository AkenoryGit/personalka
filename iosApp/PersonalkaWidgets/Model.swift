import Foundation

/// Общая папка приложения и виджетов (App Group): приложение кладёт сюда кадры (Kotlin, `WidgetFrames`).
enum Shared {
    static let group = "group.com.akenory.personalka"
    static let key = "widget.timeline"
}

enum Phase: String, Decodable {
    case now = "NOW", next = "NEXT", done = "DONE", empty = "EMPTY"
}

enum Mood: String, Decodable {
    case hello = "HELLO", train = "TRAIN", soon = "SOON", rest = "REST", sleep = "SLEEP", win = "WIN"
}

/// Деньги месяца готовыми строками; `curve` и `ahead` — высоты графика в тысячных, `heat` — дни календаря, 0…4.
struct Money: Decodable, Equatable {
    struct Bonus: Decodable, Equatable {
        let part: Int
        let big: String
        let small: String
        let tier: Int
        let top: Bool
    }

    let name: String
    let month: String
    // WidgetFrames пропускает прогноз, если всё уже начислено или скрытые суммы нечем заменить.
    let monthEnd: String?
    var gain: String?
    var done: Int?
    var plan: String?
    var percent: String?
    let planDone: Bool
    let curve: [Int]
    let ahead: [Int]
    var level: Int?
    let heat: [Int]
    var bonus: Bonus?
}

/// То, что меняется раз в сутки: число и календарь месяца, деньги, сколько дней до выплаты.
struct Day: Decodable, Equatable {
    struct Pay: Decodable, Equatable {
        /// Пусто — выплата сегодня.
        let days: String
        let unit: String
        var line: String?
    }

    let day: Int
    let skip: Int
    let length: Int
    var noMoney: String?
    var money: Money?
    var pay: Pay?

    init(day: Int, skip: Int, length: Int) {
        self.day = day
        self.skip = skip
        self.length = length
    }

    /// Число и календарь по часам телефона — когда записи приложения ещё нет.
    init(_ date: Date, _ calendar: Calendar = Calendar(identifier: .gregorian)) {
        let first = calendar.date(from: calendar.dateComponents([.year, .month], from: date)) ?? date
        self.init(day: calendar.component(.day, from: date), skip: (calendar.component(.weekday, from: first) + 5) % 7, length: calendar.range(of: .day, in: .month, for: date)?.count ?? 30)
    }
}

/// «Сейчас»: что написано над крупным временем, само время или отсчёт до минуты `until`, под ним.
struct Clock: Decodable, Equatable {
    let note: String
    var big: String?
    var until: Date?
    var sub: String?
    var bottom: String?
}

struct Lane: Decodable, Equatable {
    let label: String
    let name: String
    var pill: String?
    var sub: String?
    let progress: Int
}

struct Today: Decodable, Equatable {
    let label: String
    let big: String
    var bottom: String?
}

/// День лентой: минуты от полуночи.
struct Strip: Decodable, Equatable {
    struct Mark: Decodable, Equatable {
        let from: Int
        let to: Int
        let color: Int
        let done: Bool
        let running: Bool

        init(from: Int, to: Int, color: Int, state: Int) {
            self.from = from
            self.to = to
            self.color = color
            done = state == 1
            running = state == 2
        }

        init(from decoder: Decoder) throws {
            var list = try decoder.unkeyedContainer()
            self.init(from: try list.decode(Int.self), to: try list.decode(Int.self), color: try list.decode(Int.self), state: try list.decode(Int.self))
        }
    }

    let from: Int
    let to: Int
    let marks: [Mark]
}

struct Mascot: Decodable, Equatable {
    let mood: Mood
    let title: String
    let line: String
    var pill: String?
    var until: Date?
}

/// Строка расписания большого виджета.
struct Row: Decodable, Equatable {
    let id: String
    let time: String
    let name: String
    let type: String
    let color: Int
}

/// Кадр: что виджет показывает с минуты `t`.
struct Frame: Decodable, Equatable {
    var t: Date
    let d: Int
    let min: Int
    let phase: Phase
    let label: String
    var id: String?
    var name: String?
    var type: String?
    var color: Int?
    var start: Date?
    var end: Date?
    var progress: Int?
    var lockTime: String?
    var lockCount: String?
    let clock: Clock
    let lane: Lane
    let today: Today
    var strip: Strip?
    let mascot: Mascot
    let next: [Row]
    var more: String?
}

/// Запись приложения: кадры, их дни и цвета мест парами «день, ночь».
struct Frames: Decodable {
    let days: [Day]
    let colors: [[String]]
    let entries: [Frame]
    /// С этой минуты последний кадр уже неправда.
    var till: Date?

    static func read(_ text: String) -> Frames? {
        let data = Data(text.utf8)
        let decoder = JSONDecoder()
        decoder.dateDecodingStrategy = .secondsSince1970
        // У записи прежней версии нет дней и цветов — новой она не прочитается.
        return (try? decoder.decode(Frames.self, from: data)) ?? (try? decoder.decode(OldFrames.self, from: data))?.frames
    }

    /// Кадры для виджета, начиная с минуты `now`: `same` — в этом виджете оба выглядят одинаково, второй не нужен.
    /// Пустой список — записи нет или она закончилась.
    func shots(from now: Date, same: (Shot, Shot) -> Bool) -> [Shot] {
        guard !entries.isEmpty, till.map({ now < $0 }) ?? true else { return [] }
        let current = entries.lastIndex { $0.t <= now } ?? 0
        var out: [Shot] = []
        for (i, frame) in entries.enumerated() where i >= current && days.indices.contains(frame.d) {
            var frame = frame
            if i == current { frame.t = now }
            let shot = Shot(frame: frame, day: days[frame.d], colors: colors)
            if let last = out.last, same(last, shot) { continue }
            out.append(shot)
        }
        return out
    }
}

/// То, что виджет показывает с одной минуты: кадр, его день и цвета.
struct Shot {
    let frame: Frame
    let day: Day
    let colors: [[String]]

    var money: Money? { day.money }

    /// Тот же кадр, но с более поздней минуты.
    func from(_ t: Date) -> Shot {
        var frame = frame
        frame.t = t
        return Shot(frame: frame, day: day, colors: colors)
    }

    /// Цвет места: свой днём и ночью.
    func tint(_ color: Int?, _ dark: Bool) -> Tint {
        guard let color, colors.indices.contains(color), let css = dark ? colors[color].last : colors[color].first, let hex = Int(css.dropFirst(), radix: 16)
        else { return Tint(dark ? 0xA9B7C6 : 0x738497) }
        return Tint(hex)
    }
}

// MARK: Запись прежней версии

/// Запись приложения до шага 5.58: виджет видит её сразу после обновления, пока приложение не открыли. Графика,
/// календаря и прошедших тренировок в ней нет, остальное показываем как есть.
private struct OldFrames: Decodable {
    struct OldMoney: Decodable {
        let monthName: String
        let month: String
        let monthWill: String
        let todaySigned: String?
        let done: Int?
        let planPercent: String?
        let planDone: Bool?
        let tier: Int?
        let bonusPart: Int?
        let bonusBig: String?
        let bonusSmall: String?
    }

    struct OldRow: Decodable {
        let id: String
        let time: String
        let name: String
        let typePlace: String
        let light: String?
        let dark: String?
    }

    struct OldFrame: Decodable {
        let t: Date
        let phase: Phase
        let label: String
        let id: String?
        let name: String?
        let typePlace: String?
        let light: String?
        let dark: String?
        let whenText: String?
        let progress: Int?
        let start: Date?
        let end: Date?
        let next: [OldRow]
        let more: String?
        let count: String?
        let todayTotal: Int?
        let todayDone: Int?
        let laneLabel: String?
        let lane: Int?
        let moneyToday: Bool?
        let payBig: String?
        let payUnit: String?
        let payLine: String?
    }

    let money: OldMoney?
    let entries: [OldFrame]

    var frames: Frames {
        let calendar = Calendar(identifier: .gregorian)
        let minute = { (t: Date) in calendar.component(.hour, from: t) * 60 + calendar.component(.minute, from: t) }
        let clock = { (t: Date) in String(format: "%02d:%02d", minute(t) / 60, minute(t) % 60) }
        var colors: [[String]] = []
        func color(_ light: String?, _ dark: String?) -> Int {
            let pair = [light ?? "#738497", dark ?? light ?? "#A9B7C6"]
            if !colors.contains(pair) { colors.append(pair) }
            return colors.firstIndex(of: pair) ?? 0
        }
        var dates: [Date] = []
        var days: [Day] = []
        let list = entries.map { e -> Frame in
            let date = calendar.startOfDay(for: e.t)
            if !dates.contains(date) {
                dates.append(date)
                days.append(day(date, e, calendar))
            }
            let time = e.start.map(clock)
            let from = time.map { "в\u{00A0}" + $0 }, till = e.end.map { "до\u{00A0}" + clock($0) }
            let what: (note: String, big: String?, until: Date?, sub: String?, bottom: String?)
            let tyulya: (mood: Mood, title: String, line: [String?])
            switch e.phase {
            case .now:
                what = ("осталось", nil, e.end, join([e.typePlace, till]), e.next.first.map { "в\u{00A0}\($0.time) \($0.name)" } ?? "последняя сегодня")
                tyulya = (.train, "Плывём!", [e.name, till])
            case .next:
                what = ("следующая", time, nil, e.typePlace, e.count)
                tyulya = (.rest, "Окно", [from.map { $0.replacingOccurrences(of: "в\u{00A0}", with: "до\u{00A0}") }, e.name])
            default:
                what = (e.name == nil ? e.label : e.whenText ?? e.label, time, nil, e.typePlace, e.count)
                tyulya = (.sleep, "Отдыхаем", [e.name == nil ? "впереди тренировок нет" : e.whenText, from])
            }
            return Frame(
                t: e.t, d: dates.firstIndex(of: date) ?? 0, min: minute(e.t), phase: e.phase, label: e.label, id: e.id, name: e.name, type: e.typePlace, color: color(e.light, e.dark),
                start: e.start, end: e.end, progress: e.phase == .now ? e.progress : nil, lockTime: e.phase == .now ? till : from, lockCount: e.count,
                clock: Clock(note: what.note, big: what.big, until: what.until, sub: what.sub, bottom: what.bottom),
                lane: Lane(label: e.laneLabel ?? "", name: e.name ?? "Впереди свободно", pill: e.phase == .now ? till : from, sub: e.typePlace, progress: e.lane ?? 0),
                today: Today(label: "Сегодня", big: money?.todaySigned ?? "", bottom: e.todayTotal.map { "\(e.todayDone ?? 0) из \($0)" }),
                strip: strip(e, date, calendar, minute, color),
                mascot: Mascot(mood: tyulya.mood, title: tyulya.title, line: join(tyulya.line), pill: e.count),
                next: e.next.prefix(2).map { Row(id: $0.id, time: $0.time, name: $0.name, type: $0.typePlace, color: color($0.light, $0.dark)) }, more: e.more
            )
        }
        return Frames(days: days, colors: colors, entries: list, till: entries.last.map { $0.t.addingTimeInterval(86_400) })
    }

    private func join(_ parts: [String?]) -> String { parts.compactMap { $0 }.joined(separator: " · ") }

    /// Лента дня — тренировки, которые в записи ещё впереди: прошедших приложение прежней версии не передавало.
    private func strip(_ e: OldFrame, _ date: Date, _ calendar: Calendar, _ minute: (Date) -> Int, _ color: (String?, String?) -> Int) -> Strip? {
        var ids: Set<String> = []
        let marks = entries.compactMap { other -> Strip.Mark? in
            guard let id = other.id, let start = other.start, let end = other.end, calendar.isDate(start, inSameDayAs: date), ids.insert(id).inserted else { return nil }
            let state = end <= e.t ? 1 : start <= e.t ? 2 : 0
            return Strip.Mark(from: minute(start), to: minute(start) + Int(end.timeIntervalSince(start) / 60), color: color(other.light, other.dark), state: state)
        }
        guard !marks.isEmpty else { return nil }
        return Strip(from: min(420, marks.map(\.from).min() ?? 420), to: max(1260, marks.map(\.to).max() ?? 1260), marks: marks)
    }

    private func day(_ date: Date, _ e: OldFrame, _ calendar: Calendar) -> Day {
        var day = Day(date, calendar)
        if e.moneyToday == true, let m = money {
            let top = m.bonusSmall == "максимум"
            day.money = Money(
                name: m.monthName, month: m.month, monthEnd: m.monthWill.replacingOccurrences(of: "будет", with: "к концу"), done: m.done, plan: m.planPercent,
                percent: m.planPercent?.replacingOccurrences(of: " плана", with: ""), planDone: m.planDone ?? false, curve: [], ahead: [], heat: [],
                bonus: m.bonusBig.map { Money.Bonus(part: m.bonusPart ?? 0, big: top ? $0 : "ещё " + $0, small: m.bonusSmall ?? "", tier: m.tier ?? 1, top: top) }
            )
        } else {
            day.noMoney = "Откройте Персоналку"
        }
        day.pay = e.payUnit.map { Day.Pay(days: e.payBig ?? "", unit: $0, line: e.payLine) }
        return day
    }
}
