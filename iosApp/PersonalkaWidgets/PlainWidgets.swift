import Foundation

private func rgb(_ hex: Int, _ alpha: Double = 1) -> Tint { Tint(hex, alpha) }

private func white(_ alpha: Double = 1) -> Tint { Tint.white(alpha) }

/// Цвета обычных виджетов: днём — светлая бумага приложения, ночью — тёмное «Сияние».
private struct Paper {
    let back: (Tint, Tint)
    let text: Tint
    let muted: Tint
    let note: Tint
    let line: [Tint]
    let area: Int
    let track: Tint
    let faint: Tint
    let plan: Tint
    let plus: Tint
    let plusBack: Tint
    let gain: Tint
    let dot: Tint
    let heat: [Tint]
    let check: Tint

    static let day = Paper(
        back: (rgb(0xFFFDF8), rgb(0xEFEAE0)), text: rgb(0x15171A), muted: rgb(0x5E5C56), note: rgb(0x4C4A45),
        line: [rgb(0x00897B), rgb(0x2F6FD0), rgb(0x6A3FBF)], area: 0x2F6FD0, track: rgb(0xDDD8CC), faint: rgb(0xE4DFD3), plan: rgb(0x77746C),
        plus: rgb(0x0B6B34), plusBack: rgb(0xD3F0D8), gain: rgb(0x0B6B34), dot: rgb(0xE9502F).louder,
        heat: [rgb(0xE3DED2), rgb(0xB9DDD6), rgb(0x6FBDB2), rgb(0x2B948A), rgb(0x0B6660)], check: white()
    )
    static let night = Paper(
        back: (rgb(0x0F2B3C), rgb(0x2A1E5C)), text: rgb(0xF6F3EC), muted: rgb(0xD3DAE8), note: rgb(0xD3DAE8),
        line: [rgb(0x5FF0D2), rgb(0x7CB8FF), rgb(0xB79BFF)], area: 0x6FD8E6, track: white(0.17), faint: white(0.11), plan: rgb(0xBAC3D6),
        plus: rgb(0x0C2B1A), plusBack: rgb(0x8CF0B4), gain: rgb(0x8CF0B4), dot: rgb(0xFF8A6E).louder,
        heat: [white(0.12), rgb(0x2C6E78), rgb(0x2F9C98), rgb(0x4BCBB6), rgb(0x9BF5DC)], check: rgb(0x0F2B3C).louder
    )
}

/// Слова виджетов — те же, что в `WidgetRules` (Kotlin).
enum Words {
    static let noData = "Откройте Персоналку"
    static let plan = "план"
    static let noPlan = "план не задан"
    static let noToday = "Сегодня тренировок нет"
    static let noTiers = "Ступеней нет"
    static let noPayday = "Выплат впереди нет"
    static let payday = "До получки"
    static let paydayToday = "Получка"
    static let within = "через"
}

/// Обычные виджеты (шаги 5.10 и 5.58) — близнец `PlainWidgets.kt` на Android: спокойные, у каждого своя картинка —
/// график месяца, календарь по дням, круг времени, лента дня. Числа рисунка — из макета
/// `docs/mockups/widgets/src/plain.py`: средний — 340 × 160, маленький — 160 × 160, большой — 340 × 380.
extension WidgetBoard {
    private var paper: Paper { dark ? .night : .day }

    private func back() {
        guard !bare else { return }
        rect(0, 0, w, h, diagonal(paper.back.0, paper.back.1))
        guard dark else { return }
        rect(0, 0, w, h, radial(w * 0.08, 0, w * 0.62, h * 0.62, (0, rgb(0x1AA39A, 0.42)), (1, rgb(0x1AA39A, 0))))
        rect(0, 0, w, h, radial(w, h, w * 0.7, h * 0.6, (0, rgb(0x7A4BE0, 0.5)), (1, rgb(0x7A4BE0, 0))))
    }

    // MARK: Деньги: как рос месяц и дойдёт ли до плана

    func medium(_ shot: Shot?) {
        back()
        guard let shot, let m = shot.money else {
            lull(0, 58, w - 22, h - 58, 3.6)
            words(shot?.day.noMoney ?? Words.noData, 20, 44, 22, .heavy, paper.text, w - 60)
            return
        }
        let more = h - 160
        // У высокого виджета график ниже, а сверху просторнее.
        let top = 58 + more * 0.25
        let down = more * 0.12
        let pillWide = m.gain.map { width($0, 13.5, .bold) + 20 } ?? 0
        // Широкая сумма не упирается в плашку: чуть мельче, а от 30 проходит под ней.
        let sum = min(35, max(30, 35 * (w - 42 - pillWide) / max(1, width(m.month, 35, .heavy))))
        let wide = min(w - 60, width(m.month, sum, .heavy))
        let planFrom = max(w - 114, 20 + wide + 12 + width(Words.plan, 13, .semi))
        // Ноль — чуть выше края: в первые дни месяца точка «сегодня» не прячется в скруглённом углу.
        if let planY = chart(m, shot.day, 0, top, w - 22, h - top - lift, 3.6, planFrom: planFrom, floor: h) {
            text(Words.plan, planFrom - 4, planY + 4.5, 13, .semi, paper.muted, .end)
        }
        text(m.name, 20, 28 + down, 14, .semi, paper.muted, most: w - 44 - pillWide)
        text(m.month, 20, 62 + down, sum, .heavy, paper.text, most: w - 60, secret: true)
        text(m.plan, 20, 82 + down, 14.5, .bold, paper.text, secret: true)
        pill(m.gain, w - 16, 13 + down * 0.5, 13.5, paper.plus, paper.plusBack, 10, .bold, .end, secret: true)
        text(m.monthEnd, w - 22, h - 11, 13, .semi, paper.text, .end, secret: true)
    }

    /// График «Зарплаты»: заработано с начала месяца — линией, дальше прогноз — точками, план — пунктиром с `planFrom`.
    /// Высоты уже посчитаны в тысячных; тень под линией — до `floor`. Возвращает строку подписи «план».
    private func chart(_ m: Money, _ day: Day, _ x0: Double, _ y0: Double, _ wide: Double, _ high: Double, _ line: Double, planFrom: Double, step: Int = 1, floor: Double? = nil) -> Double? {
        guard m.curve.count >= 2 || m.ahead.count >= 2 else {
            lull(x0, y0, wide, high, line)
            return nil
        }
        let px = { (i: Int) in x0 + wide * Double(i) / Double(day.length) }
        let py = { (v: Int) in y0 + high - high * Double(v) / 1000 }
        let last = m.curve.count - 1
        let points = m.curve.enumerated().filter { $0.offset % step == 0 || $0.offset == last }.map { Spot(px($0.offset), py($0.element)) }
        if points.count > 1, let a = points.first, let b = points.last {
            let floor = floor ?? y0 + high
            var area = smooth(points)
            area.line(b.x, floor)
            area.line(a.x, floor)
            area.close()
            shape(area, vertical(points.map(\.y).min() ?? y0, floor, (0, rgb(paper.area, 0.34)), (1, rgb(paper.area, 0.02))))
        }
        let planY = m.level.map(py)
        if let planY { self.line(planFrom, planY, x0 + wide, planY, 1.6, paper.plan, dash: [3, 5]) }
        let ahead = m.ahead.enumerated().map { Spot(px(max(0, last) + $0.offset), py($0.element)) }
        if ahead.count > 1 { stroke(smooth(ahead), line, paper.line[2], dash: [0.1, line * 1.9]) }
        if points.count > 1 { stroke(smooth(points), line, linear(x0, 0, x0 + wide, 0, (0, paper.line[0]), (0.55, paper.line[1]), (1, paper.line[2]))) }
        if let today = points.last {
            let x = max(14, today.x)
            circle(x, today.y, line * 2.7, paper.dot.clear(0.25))
            if !bare { circle(x, today.y, line * 1.45 + 1.1, paper.back.0) }
            circle(x, today.y, line * 1.45 - 0.8, paper.dot)
        }
        return planY
    }

    /// Графику пока не из чего — тихая волна вместо пустоты.
    private func lull(_ x0: Double, _ y0: Double, _ wide: Double, _ high: Double, _ line: Double) {
        let points = [(0, 0.1), (0.3, 0.3), (0.55, 0.42), (0.8, 0.7), (1, 0.82)].map { Spot(x0 + wide * $0.0, y0 + high * (1 - $0.1)) }
        stroke(smooth(points), line, paper.track, dash: [0.1, line * 1.9])
    }

    /// Плавная линия через точки: без петель, вниз не заваливается.
    private func smooth(_ points: [Spot]) -> Outline {
        Outline {
            $0.move(points[0].x, points[0].y)
            for (a, b) in zip(points, points.dropFirst()) {
                let m = (a.x + b.x) / 2
                $0.curve(m, a.y, m, b.y, b.x, b.y)
            }
        }
    }

    // MARK: Месяц: календарь по дням, темнее — больше заработано

    func month(_ shot: Shot?) {
        back()
        let m = shot?.money
        let day = shot?.day ?? Day(now)
        let rows = Double((day.skip + day.length + 6) / 7)
        let gap = 3.7
        let cell = (w - 30 - 6 * gap) / 7
        // Высота строки — под высоту виджета: шесть недель чуть ниже, у высоких виджетов — чуть выше квадрата.
        let pitch = min((h - 60 - 7.5) / rows, cell * 1.22 + 3.1)
        let high = pitch - 3.1
        let spare = max(0, h - 60 - 7.5 - pitch * rows)
        let top = 60 + spare * 0.6
        for number in 1...day.length {
            let i = day.skip + number - 1
            let x = 15 + Double(i % 7) * (cell + gap)
            let y = top + Double(i / 7) * pitch
            let radius = min(4.6, high * 0.32)
            guard let m, number <= day.day else {
                stroke(.rounded(x + 0.8, y + 0.8, x + cell - 0.8, y + high - 0.8, radius - 0.6), 1.3, paper.plan.clear(0.75), dash: [2.2, 2.4], round: false)
                continue
            }
            let heat = m.heat.indices.contains(number - 1) ? m.heat[number - 1] : 0
            rect(x, y, x + cell, y + high, paper.heat[max(0, min(4, heat))], radius)
            if number == day.day { stroke(.rounded(x - 2.2, y - 2.2, x + cell + 2.2, y + high + 2.2, radius + 1.8), 2.4, paper.dot) }
        }
        let down = spare * 0.3
        guard let m else {
            words(shot?.day.noMoney ?? Words.noData, 15, 28 + down, 15.5, .heavy, paper.text, w - 28)
            return
        }
        let percent = text(m.percent, w - 15, 26 + down, 13, .bold, paper.text, .end, secret: true)
        text(m.name, 15, 26 + down, 13, .semi, paper.muted, most: w - 36 - percent)
        text(m.month, 15, 50 + down, 24, .heavy, paper.text, most: w - 28, secret: true)
    }

    // MARK: Сейчас: время бежит по краю

    func now(_ shot: Shot?) {
        back()
        let inset = 7.5, r = 21.0
        let edge = Outline {
            $0.move(w / 2, inset)
            $0.line(w - inset - r, inset)
            $0.arc(w - inset - r, inset + r, r, r, -90, 90)
            $0.line(w - inset, h - inset - r)
            $0.arc(w - inset - r, h - inset - r, r, r, 0, 90)
            $0.line(inset + r, h - inset)
            $0.arc(inset + r, h - inset - r, r, r, 90, 90)
            $0.line(inset, inset + r)
            $0.arc(inset + r, inset + r, r, r, 180, 90)
            $0.line(w / 2, inset)
        }
        stroke(edge, 7, paper.track)
        let cx = w / 2
        let room = w - 38
        let shift = (h - 160) / 2
        guard let shot else {
            words(Words.noData, cx, 78 + shift, 17, .heavy, paper.text, room, .center)
            return
        }
        let f = shot.frame, clock = f.clock
        if let progress = f.progress, progress > 0 { stroke(edge, 7, shot.tint(f.color, dark).louder, part: Double(progress) / 1000) }
        guard let name = f.name else {
            text(clock.note, cx, 74 + shift, 22, .heavy, paper.text, .center, most: room)
            if let sub = clock.sub { words(sub, cx, 96 + shift, 13.5, .semi, paper.muted, room, .center, step: 18) }
            return
        }
        text(clock.note, cx, 40 + shift, 13, .semi, paper.muted, .center, most: room - 8)
        if let until = clock.until {
            countdown(until, cx, 76 + shift, 38, paper.text, .center, most: room)
        } else {
            text(clock.big, cx, 76 + shift, 38, .heavy, paper.text, .center, most: room)
        }
        text(name, cx, 99 + shift, 17, .bold, paper.text, .center, most: room, secret: true)
        text(f.type, cx, 117 + shift, 13.5, .semi, paper.muted, .center, most: room)
        text(clock.bottom, cx, 138 + shift, 13, .semi, paper.text, .center, most: room - 8, secret: true)
    }

    // MARK: Большой: деньги, весь день лентой, кто сейчас и дальше

    func large(_ shot: Shot?) {
        back()
        guard let shot else {
            words(Words.noData, 20, 60, 26, .heavy, paper.text, w - 40)
            peek(.hello, 92)
            return
        }
        if let m = shot.money {
            let x0 = 190 + (w - 340) * 0.35
            if let planY = chart(m, shot.day, x0, 20, w - 20 - x0, 66, 3.2, planFrom: x0 + 36, step: 3) {
                text(Words.plan, x0 + 32, planY + 4.5, 12.5, .semi, paper.muted, .end)
            }
            text(m.name, 20, 30, 14, .semi, paper.muted)
            text(m.month, 20, 64, 33, .heavy, paper.text, most: x0 - 26, secret: true)
            text(m.gain ?? m.plan, 20, 86, 14.5, .bold, m.gain == nil ? paper.text : paper.gain, most: x0 - 26, secret: true)
        } else {
            words(shot.day.noMoney ?? Words.noData, 20, 48, 23, .heavy, paper.text, w - 60)
        }
        strip(shot)
        card(shot)
        var y = 252.0
        for row in shot.frame.next {
            let tint = shot.tint(row.color, dark)
            rect(16, y, w - 16, y + 30, tint.clear(dark ? 0.17 : 0.15), 10)
            rect(16, y, 21, y + 30, tint, 2.5)
            text(row.time, 30, y + 20, 14, .bold, paper.text)
            let type = text(row.type, w - 26, y + 20, 13, .semi, paper.note, .end, most: w * 0.4)
            text(row.name, 78, y + 20, 15, .bold, paper.text, most: w - 26 - type - 8 - 78, secret: true)
            tap(16, y, w - 16, y + 30, row.id, "\(row.time) \(row.name)")
            y += 34
        }
        // Дальше пусто — подпись встаёт сразу под карточку, а место внизу занимает Тюля.
        let free = shot.frame.next.isEmpty
        text(shot.frame.more, w / 2, free ? 262 : h - 10, 13, .semi, paper.muted, .center, most: w - 32)
        if free { peek(shot.frame.mascot.mood, shot.frame.more == nil ? 254 : 272) }
    }

    /// Тюля выглядывает снизу посередине: макушка — на высоте `top`.
    private func peek(_ mood: Mood, _ top: Double) {
        // Столько от Тюли видно, когда он выглядывает: ниже — уже за краем.
        let seen = 168.0
        let k = max(0.4, min(1.1, (h - top) / seen))
        seal(mood.art, w / 2 - 100 * k, h - seen * k, k)
    }

    /// День лентой: сделанные — с галочкой, впереди — светлее, черта — сейчас.
    private func strip(_ shot: Shot) {
        rect(16, 108, w - 16, 142, paper.faint, 12)
        guard let strip = shot.frame.strip else {
            text(Words.noToday, w / 2, 129.5, 13, .semi, paper.muted, .center)
            return
        }
        let px = { (minute: Int) in 20 + (self.w - 40) * Double(minute - strip.from) / Double(strip.to - strip.from) }
        for mark in strip.marks {
            let left = px(mark.from)
            let right = max(px(mark.to), left + 6)
            rect(left, 113, right, 137, shot.tint(mark.color, dark).clear(mark.done || mark.running ? 1 : 0.42), 6)
            if mark.done, right - left > 11 { stroke("M\((left + right) / 2 - 4),125 l3,3.2 l5.4,-6", 2.3, paper.check) }
        }
        if shot.frame.phase == .now || shot.frame.phase == .next {
            let x = px(max(strip.from, min(strip.to, shot.frame.min)))
            line(x, 105, x, 145, 3, paper.dot)
            circle(x, 104, 4.4, paper.dot)
        }
        let middle = Int((Double(strip.from + strip.to) / 2 / 60).rounded()) * 60
        text(hour(strip.from), 20, 159, 12, .semi, paper.muted)
        text(hour(middle), px(middle), 159, 12, .semi, paper.muted, .center)
        text(hour(strip.to), w - 20, 159, 12, .semi, paper.muted, .end)
    }

    /// Идущая или ближайшая: карточка наполняется временем.
    private func card(_ shot: Shot) {
        let top = 172.0, bottom = 242.0
        let f = shot.frame, clock = f.clock
        let tint = f.name == nil ? paper.muted : shot.tint(f.color, dark)
        let edge = f.progress.flatMap { $0 > 0 ? 16 + (w - 32) * Double($0) / 1000 : nil }
        inside(.rounded(16, top, w - 16, bottom, 18)) {
            rect(16, top, w - 16, bottom, dark ? white(0.1) : tint.clear(0.16))
            if let edge { rect(16, top, edge, bottom, tint.clear(dark ? 0.42 : 0.24)) }
        }
        guard let name = f.name else {
            text(clock.note, 32, 204, 22, .heavy, paper.text, most: w - 64)
            text(clock.sub, 32, 226, 14, .semi, paper.text, most: w - 64)
            return
        }
        let big = clock.until.map { countdown($0, w - 32, 206, 25, paper.text, .end, most: 110) } ?? text(clock.big, w - 32, 206, 25, .heavy, paper.text, .end, most: 110)
        let note = text(clock.note, w - 32, 226, 13, .semi, paper.note, .end, most: 130)
        let title = text(name, 32, 204, 22, .heavy, paper.text, most: w - 64 - big - 10, secret: true)
        let sub = text(clock.sub, 32, 226, 14, .semi, paper.text, most: w - 64 - note - 8)
        // Яркая черта — только между словами: по буквам и цифрам она бы их перечеркнула.
        if let edge, edge < 28 || edge - 3 > w - 28 || (edge - 3 > 36 + max(title, sub) && edge < w - 36 - max(big, note)) {
            inside(.rounded(16, top, w - 16, bottom, 18)) { rect(edge - 3, top, edge, bottom, tint) }
        }
        if let id = f.id { tap(16, top, w - 16, bottom, id, "\(clock.note) \(name)") }
    }

    private func hour(_ minute: Int) -> String { String(format: "%02d", minute / 60) }

    private var lift: Double { 10 }
}

extension Mood {
    /// Рисунок Тюли под настроение: он же — в большом виджете.
    var art: String {
        switch self {
        case .hello: return "WidgetHello"
        case .train: return "WidgetTrain"
        case .soon: return "WidgetSoon"
        case .rest: return "WidgetRest"
        case .sleep: return "WidgetSleep"
        case .win: return "WidgetWin"
        }
    }
}
