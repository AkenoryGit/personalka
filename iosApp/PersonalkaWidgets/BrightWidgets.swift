import Foundation

private func rgb(_ hex: Int, _ alpha: Double = 1) -> Tint { Tint(hex, alpha) }

private func white(_ alpha: Double = 1) -> Tint { Tint.white(alpha) }

/// Яркие виджеты (шаги 5.10а и 5.58) — близнец `BrightWidgets.kt` на Android: каждый — сцена во весь размер, без слов
/// понятно, как дела. Числа рисунка — из макета `docs/mockups/widgets/src/scenes.py`: средний — 340 × 160, маленький —
/// 160 × 160. Виджет выше или шире — лишнее достаётся воде, небу и Тюле. День и ночь не различаются: сцена своя, а у
/// «Дня» небо меняется по часам.
extension WidgetBoard {
    // MARK: Бассейн плана: вода поднимается к отметке

    func pool(_ shot: Shot?) {
        let more = h - 160
        let m = shot?.money
        let part = m?.done.map { Double($0) / 1000 }
        let top = 38.0
        // В начале месяца воды — на донышке; план не задан — просто полбассейна, без отметки.
        let y = top + (h - top) * (1 - max(0.05, min(1, part ?? 0.5)))
        if !bare { rect(0, 0, w, h, vertical(0, h, (0, rgb(0x0E4A9C)), (1, rgb(0x072A5E)))) }
        for q in stride(from: 20.0, to: w, by: 20) { line(q, 0, q, h, 1, white(0.07), round: false) }
        for q in stride(from: 14.0, to: h, by: 20) { line(0, q, w, q, 1, white(0.07), round: false) }
        // Без фона плашка «план» прозрачная: пунктир её обходит.
        let mark = 20 + width(Words.plan, 12, .bold) + 18
        if part != nil { line(bare ? mark + 5 : 0, top, w, top, 2, white(0.75), dash: [7, 6], round: false) }

        shape(wave(y, 7, 86, 20, bottom: h), vertical(y - 4, h, (0, rgb(0x63C5FF, 0.85)), (1, rgb(0x1565C0, 0.85))))
        let swims = part.map { $0 > 0.8 } ?? false
        let k = (swims ? 0.6 : 0.68) * (1 + more / 160 * 0.45)
        let sealTop = max(2 - 20 * k, y - (swims ? 92 : 103) * k)
        above(y + 14) { seal(m?.planDone == true ? "WidgetHappy" : swims ? "WidgetSwim" : "WidgetHello", w - 24 - 106 * k - (swims ? 42 : 53), sealTop, k) }
        // У поверхности вода прозрачнее, глубже тела не видно.
        let deep = max(y + 60, h) - y - 3
        shape(
            wave(y + 9, 6, 96, -14, bottom: h),
            vertical(y + 3, y + 3 + deep, (0, rgb(0x2A8FE6, 0.62)), (34 / deep, rgb(0x1A73CF, 0.93)), (50 / deep, rgb(0x1565C0)), (1, rgb(0x0A3C8F)))
        )
        let foam = rgb(0xD6F1FF)
        stroke(wave(y + 9, 6, 96, -14, bottom: nil), 2.4, linear(0, 0, w, 0, (0, foam.clear(0)), (0.5, foam.clear(0)), (0.68, foam.clear(0.95)), (1, foam.clear(0.95))))
        for (x0, wide) in [(150.0, 16.0), (196, 26), (300, 18)] {
            let x = x0 + w - 340
            let ray = Outline {
                $0.move(x, y + 14)
                $0.line(x + wide, y + 14)
                $0.line(x + wide * 2 + 26, y + 14 + h)
                $0.line(x + wide - 26, y + 14 + h)
                $0.close()
            }
            shape(ray, vertical(y + 14, y + 14 + h, (0, white(0)), (0.2, white(0.11)), (1, white(0))))
        }
        for (x, by, r) in [(222.0, 128.0, 4.0), (236, 112, 2.6), (318, 120, 5), (306, 138, 3), (206, 146, 3)] where by + more > y + 16 {
            bubble(x + w - 340, by + more, r)
        }
        // Под буквами вода темнее; нет отметки «план» — тень до самого верха, без видимого края.
        if !bare { rect(0, part == nil ? 0 : top + 2, 232, h, linear(0, 0, 232, 0, (0, rgb(0x062A63, 0.5)), (0.55, rgb(0x062A63, 0.36)), (1, rgb(0x062A63, 0)))) }

        if part != nil { pill(Words.plan, 20, top - 11, 12, rgb(0x0A3C8F), rgb(0xFFD54A), 9, .bold) }
        let room = w - 152 * (1 + more / 160 * 0.3)
        guard let m else {
            words(shot?.day.noMoney ?? Words.noData, 20, 108 + more, 21, .heavy, white(), room)
            return
        }
        text(m.name, 20, 78 + more, 14, .medium, white(0.95))
        text(m.month, 20, 113 + more, 36, .heavy, white(), most: room, secret: true)
        text(m.plan ?? Words.noPlan, 20, 138 + more, 17, .bold, white(), most: room, secret: m.plan != nil)
    }

    // MARK: Дорожка: Тюля плывёт вместе с тренировкой

    func lane(_ shot: Shot?) {
        let more = h - 160
        let pool = 84 + more * 0.35
        let k = max(1, min(1.5, (h - pool) / 76))
        if !bare {
            rect(0, 0, w, h, vertical(0, h, (0, rgb(0x00796B)), (1, rgb(0x004D43))))
            rect(0, pool, w, h, vertical(pool, h, (0, rgb(0x2AD1C0)), (1, rgb(0x00897B))))
        }
        for y in stride(from: pool + 16, to: h, by: 14) {
            for x in stride(from: -20 + Double(Int(y) * 7 % 31), to: w, by: 56) { stroke("M\(x),\(y) q14,-9 28,0 q14,9 28,0", 2.4, white(0.2)) }
        }
        // Финиш — жёлтый щит с крестом.
        rect(w - 15, pool + 6, w, h, rgb(0xFFC93C))
        line(w - 15, (pool + h) / 2 + 1, w, (pool + h) / 2 + 1, 3.4, rgb(0x7A5200), round: false)
        line(w - 7, pool + 6, w - 7, h, 3.4, rgb(0x7A5200), round: false)
        rope(pool - 3, 0)

        let lane = shot?.frame.lane
        let part = Double(lane?.progress ?? 0) / 1000
        moved(104 * k + (w - 196 * k) * part, pool, k) {
            // Тренировка идёт — за Тюлей след и брызги; ждёт или закончил — вода спокойная.
            let swims = shot?.frame.phase == .now
            if swims {
                for (from, long, at, wide, alpha) in [(92.0, 30.0, 27.0, 4.0, 0.7), (100, 46, 38, 5, 0.9), (90, 24, 50, 4, 0.65), (136, 22, 29, 3, 0.4), (160, 26, 44, 3, 0.4)] {
                    line(-from, at, -from - long, at, wide, white(alpha))
                }
            }
            art("WidgetLane", -110 * 0.84, 32 - 74 * 0.84, 194 * 0.84, 114 * 0.84)
            let foam = "M-86,46 q14,-9 28,0 t28,0 t28,0 t28,0 t28,0 t26,0"
            // Живот под водой: к краям плёнка воды сходит на нет.
            shape("\(foam) V\((h - pool) / k + 10) H-86 Z", radial(0, 44, 92, 34, (0, rgb(0x12A594, 0.72)), (0.55, rgb(0x12A594, 0.62)), (1, rgb(0x12A594, 0))))
            stroke(foam, 4.6, white(0.95))
            if swims {
                for (dx, dy, r) in [(78.0, -10.0, 3.4), (86, 0, 2.6), (80, 8, 3), (32, -54, 2.6), (24, -62, 1.8), (-94, -6, 3), (-102, 4, 4), (-92, 12, 3.4)] { circle(dx, 32 + dy, r, white(0.95)) }
            }
        }
        rope(h - 9, 6)

        let down = (pool - 84) * 0.5
        guard let lane else {
            words(Words.noData, 20, 52 + down, 24, .heavy, white(), w - 40)
            return
        }
        text(lane.label, 20, 28 + down, 12, .bold, rgb(0xB2F5EA))
        pill(lane.pill, w - 16, 13 + down, 15, rgb(0x004D43), white(), 12, .bold, .end)
        let sub = text(lane.sub, w - 18, 60 + down, 14, .semi, white(0.95), .end)
        text(lane.name, 20, 58 + down, 28, .heavy, white(), most: w - 40 - (sub > 0 ? sub + 8 : 0), least: 0.7, secret: true)
    }

    /// Поплавки дорожки: два белых, два красных.
    private func rope(_ y: Double, _ phase: Double) {
        line(0, y + 8.5, w, y + 8.5, 9, rgb(0x00332E, 0.25), round: false)
        for (i, x) in stride(from: -phase, to: w, by: 12.6).enumerated() {
            rect(x, y, x + 11, y + 9, i % 4 < 2 ? white() : rgb(0xFF5252), 3.4)
            rect(x + 1.5, y + 1.2, x + 9.5, y + 3.6, white(0.6), 1.2)
        }
    }

    // MARK: Тюля: настроение вашего дня

    func tyulya(_ shot: Shot?) {
        let more = h - 160
        let mood = shot?.frame.mascot.mood ?? .hello
        let look = Look.of(mood)
        let right = w - 340
        let cx = 248 + right
        if !bare { rect(0, 0, w, h, diagonal(rgb(look.from), rgb(look.to))) }
        switch mood {
        case .train, .win: rays(cx, 92 + more, white(0.2))
        case .soon: for r in [60.0, 92, 126] { circle(cx, 96 + more, r * (1 + more / 160 * 0.4), white(0.13)) }
        case .rest, .hello:
            circle(cx + 58, 26, 26, rgb(0xFFF3C4, 0.3))
            circle(cx + 58, 26, 17, rgb(0xFFF3C4))
        case .sleep:
            for (x, y, r, alpha) in [(178.0, 22.0, 1.6, 0.9), (172, 100, 1.1, 0.7), (150, 14, 1.2, 0.6), (326, 70, 1.5, 0.8), (120, 34, 1, 0.6), (244, 14, 1.3, 0.8), (186, 88, 1.2, 0.5)] {
                circle(x + right, y, r, white(alpha))
            }
            moved(right, 0) { shape("M322,14 a17,17 0 1,0 11,29 a14,14 0 0,1 -11,-29 Z", rgb(0xFFE9A8)) }
        }
        if mood == .win { confetti(206 + right) }
        let grow = 1 + more / 160 * 0.4
        let k = look.k * grow
        let sealX = w - 340 + look.x + 200 * look.k - 200 * k
        let sealY = h + (look.y + 200 * look.k - 160) * grow - 200 * k
        if mood == .sleep {
            for (dx, dy, size) in [(18.0, 40.0, 15.0), (27, 23, 20), (41, 5, 26)] { letterZ(sealX + dx, sealY + dy, size) }
        }
        seal(mood.art, sealX, sealY, k)
        if mood != .sleep, mood != .win {
            shape(wave(142 + more, 6, 74, 8, bottom: h), rgb(0x8EDBFF))
            shape(wave(149 + more, 5, 88, -20, bottom: h), vertical(144 + more, h, (0, rgb(0x38B6FF)), (1, rgb(0x1284DB))))
        }

        // Буквы — до щеки Тюли, а тёмные очки шире щёк; у высокого виджета — ближе к середине.
        let room = sealX + (mood == .rest ? 27 : 34) * k - 24
        let shift = more * 0.3 + (mood == .sleep || mood == .win ? 8 : 0)
        guard let mascot = shot?.frame.mascot else {
            words(Words.noData, 20, 58 + shift, 26, .heavy, look.ink, room)
            return
        }
        text(mascot.title, 20, 50 + shift, mascot.title.count < 8 ? 34 : 31, .heavy, look.ink, most: room, least: 0.7)
        // «Никитин А. · до 11:50» с длинным именем — в две строки, чтобы время осталось видно.
        let halves = mascot.line.components(separatedBy: " · ")
        let long = width(mascot.line, 15, .semi) * 0.88 > room
        var y = 75 + shift
        if long, halves.count != 2 {
            words(mascot.line, 20, y, 15, .semi, look.ink, room, step: 19, secret: true)
            y += 38
        } else {
            for line in long ? halves : [mascot.line] {
                text(line, 20, y, 15, .semi, look.ink, most: room, secret: true)
                y += 19
            }
        }
        if let until = mascot.until {
            pillCountdown(Words.within, until, 20, y - 4, 13.5, look.ink, look.pill, 12)
        } else {
            pill(mascot.pill, 20, y - 4, 13.5, look.ink, look.pill, 12, most: room)
        }
    }

    /// «z» сна — часть рисунка, а не слово: экранный диктор её не читает.
    private func letterZ(_ x: Double, _ y: Double, _ size: Double) {
        let s = size * 0.5
        stroke("M\(x),\(y - s) h\(s) l\(-s),\(s) h\(s)", size * 0.13, rgb(0xD9D2FF))
    }

    private func rays(_ cx: Double, _ cy: Double, _ tint: Tint) {
        let r = max(330, w + h)
        shape(Outline {
            for i in 0..<16 {
                let a = 2 * Double.pi * Double(i) / 16
                let b = a + .pi / 16
                $0.move(cx, cy)
                $0.line(cx + r * cos(a), cy + r * sin(a))
                $0.line(cx + r * cos(b), cy + r * sin(b))
                $0.close()
            }
        }, tint)
    }

    /// Конфетти вокруг Тюли и по верху — на буквы не попадает. Каждый раз одно и то же: виджет не мельтешит.
    private func confetti(_ free: Double) {
        var dice = Dice(11)
        let colors = [0xFF5252, 0xFFD54A, 0x40C4FF, 0xFFFFFF, 0xB388FF]
        var left = min(90, Int(40 * (w * h) / (340 * 160)))
        while left > 0 {
            let x = 4 + dice.part() * (w - 12)
            let y = 2 + dice.part() * (h - 8)
            if x < free, y > 16 { continue }
            let wide = [5.0, 6, 8][dice.below(3)]
            let high = [9.0, 4, 6][dice.below(3)]
            turned(Double(dice.below(91)), x + wide / 2, y + high / 2) { rect(x, y, x + wide, y + high, rgb(colors[dice.below(5)], 0.95), 1.6) }
            left -= 1
        }
    }

    // MARK: Бонус: Тюля на своей ступени, золотая — следующая

    func bonus(_ shot: Shot?) {
        let more = h - 160
        let side = (w - 160) / 2
        if !bare { rect(0, 0, w, h, diagonal(rgb(0x7C4DFF), rgb(0x3A1A9E), 0.6)) }
        for r in [26.0, 46, 70] { circle(138 + side, 66 + more, r, white(0.07)) }
        let bonus = shot?.money?.bonus
        moved(side, more) {
            step(-side, 52, 24, 0x7C5CF0, 0x4E2BC4)
            step(108, 160 + side, 62, 0xFFE27A, 0xF2A900)
            if let bonus, bonus.top {
                above(98) { seal("WidgetHappy", 103, 98 - 62 * 0.5 - 22, 0.31) }
                step(108, 160 + side, 62, 0xFFE27A, 0xF2A900)
                star(137, 19)
            } else {
                if let bonus {
                    // Путь прыжка: точки — сколько до ступени уже набрано.
                    for i in 0..<8 {
                        let a = Double(i) / 7
                        circle(86 + 46 * a, 78 - 26 * sin(.pi * (0.18 + 0.62 * a)) + 6 * a, 2.6, Int(a * 1000) <= bonus.part ? rgb(0xFFE27A) : white(0.4))
                    }
                    star(134, 70)
                }
                above(120) { seal(bonus == nil ? "WidgetSleep" : "WidgetHello", 47, 76, 0.33) }
            }
            step(54, 106, 40, 0xDCD0FF, 0xA48AF7)
        }
        guard let shot else { return words(Words.noData, 16, 34, 19, .heavy, white(), w - 28) }
        guard shot.money != nil else { return words(shot.day.noMoney ?? Words.noData, 16, 32, 17, .heavy, white(), w - 28) }
        guard let bonus else {
            text(Words.noTiers, 16, 34, 20, .heavy, white(), most: w - 28)
            return
        }
        // На последней ступени справа от слов — звезда.
        text(bonus.big, 16, 34, 22, .heavy, white(), most: bonus.top ? side + 98 : w - 28)
        text(bonus.small, 16, 52, 13, .semi, rgb(0xE9E2FF), most: w - 28)
        // Номера ступеней: на средней — нынешняя, на последней Тюля — сам на золотой.
        let middle = bonus.top ? bonus.tier - 1 : bonus.tier
        if middle > 1 { text("\(middle - 1)", side + 26, 156 + more, 15, .heavy, white(0.95), .center) }
        if middle > 0 { text("\(middle)", side + 80, 146 + more, 18, .heavy, rgb(0x2A0F80), .center, solid: true) }
        text("\(middle + 1)", side + 134, 124 + more, 18, .heavy, rgb(0x5A3600), .center, solid: true)
    }

    private func step(_ left: Double, _ right: Double, _ high: Double, _ from: Int, _ to: Int) {
        rect(left, 160 - high, right, 164, vertical(160 - high, 164, (0, rgb(from)), (1, rgb(to))), 7)
        rect(left, 160 - high, right, 166 - high, white(0.45), 3)
    }

    private func star(_ x: Double, _ y: Double) {
        moved(x, y) {
            let star = "M0,0 l4.4,9 9.9,1.4 -7.2,7 1.7,9.8 -8.8,-4.6 -8.8,4.6 1.7,-9.8 -7.2,-7 9.9,-1.4 Z"
            shape(star, rgb(0xFFF3C4))
            stroke(star, 1.4, rgb(0xF2A900))
        }
    }

    // MARK: День: солнце идёт по дуге, тренировки — точки на ней

    func day(_ shot: Shot?) {
        let more = h - 160
        let minute = shot?.frame.min ?? Calendar.current.component(.hour, from: now) * 60 + Calendar.current.component(.minute, from: now)
        let hour = Double(minute) / 60
        let night = hour >= 20.5 || hour < 5
        let (from, to, ink) = night ? (0x0B1238, 0x2E2A6B, white())
            : hour < 8 ? (0xFF9A76, 0xFFD3A1, rgb(0x3D1410))
            : hour < 17 ? (0x2E9BFF, 0x9FE0FF, rgb(0x04233F))
            : (0x5B2A86, 0xFF8A5B, white())
        if !bare { rect(0, 0, w, h, vertical(0, h, (0, rgb(from)), (1, rgb(to)))) }
        if night {
            for (x, y, r, alpha) in [(22.0, 78.0, 1.2, 0.8), (126, 18, 1, 0.6), (148, 26, 1.4, 0.8), (146, 76, 1, 0.7), (120, 98, 1.1, 0.5), (44, 104, 1, 0.5), (100, 24, 0.9, 0.6)] {
                circle(x * w / 160, y + more * 0.5, r, white(alpha))
            }
        }
        let strip = shot?.frame.strip ?? Strip(from: 7 * 60, to: 21 * 60, marks: [])
        let sea = 128 + more
        let high = 52 + more * 0.8
        let at = { (minute: Double) in max(0, min(1, (minute - Double(strip.from)) / Double(strip.to - strip.from))) }
        let px = { (minute: Double) in 16 + (self.w - 32) * at(minute) }
        let py = { (minute: Double) in sea - high * sin(.pi * at(minute)) }
        let arc = Outline {
            for i in 0...40 {
                let minute = Double(strip.from) + Double(strip.to - strip.from) * Double(i) / 40
                if i == 0 { $0.move(px(minute), py(minute)) } else { $0.line(px(minute), py(minute)) }
            }
        }
        stroke(arc, 2, white(0.75), dash: [2, 5])
        let dot = strip.marks.count > 14 ? 3.6 : 4.6
        for mark in strip.marks {
            let middle = Double(mark.from + mark.to) / 2
            circle(px(middle), py(middle), dot, mark.done ? rgb(0xFFD54A) : white(0.45))
            ring(px(middle), py(middle), dot, white(), 1.4)
        }
        let sun = Spot(px(Double(minute)), py(Double(minute)))
        if night {
            circle(w / 2, 104 + more * 0.75, 17, rgb(0xFFE9A8, 0.16))
            moved(w / 2 - 80, more * 0.75) { shape("M78,93 a12,12 0 1,0 10,19 a10.5,10.5 0 0,1 -10,-19 Z", rgb(0xFFE9A8)) }
        } else {
            circle(sun.x, sun.y, 21, rgb(0xFFE27A, 0.28))
            circle(sun.x, sun.y, 15, rgb(0xFFE27A, 0.45))
            circle(sun.x, sun.y, 10.5, rgb(0xFFC93C))
            circle(sun.x - 3, sun.y - 3, 4, white(0.7))
        }
        shape(wave(sea, 4, 52, bottom: h), vertical(sea - 2, h, (0, rgb(night ? 0x26348F : 0x1E88E5)), (1, rgb(night ? 0x0B1238 : 0x0A3C8F))))
        if !night {
            // Дорожка солнца на воде — справа, где нет подписи.
            for (long, dy) in sun.x > 92 ? [(26.0, 8.0), (16, 15)] : [(26.0, 6.0)] { line(sun.x - long / 2, sea + dy, sun.x + long / 2, sea + dy, 2.6, rgb(0xFFE27A, 0.75)) }
        }
        guard let today = shot?.frame.today else { return words(Words.noData, 16, 32, 18, .heavy, ink, w - 28) }
        text(today.label, 16, 28, 13, .semi, ink)
        text(today.big, 16, 55, 26, .heavy, ink, most: w - 28, least: 0.65, secret: true)
        text(today.bottom, 16, 152 + more, 13, .bold, white())
    }

    // MARK: До получки: сундук, а в день выплаты он открыт

    func payday(_ shot: Shot?) {
        let more = h - 160
        let side = w - 160
        let pay = shot?.day.pay
        let open = pay.map { $0.days.isEmpty } ?? false
        if !bare { rect(0, 0, w, h, vertical(0, h, (0, rgb(0xC91A5E)), (0.45, rgb(0xA00E47)), (1, rgb(0x4A0530)))) }
        moved(side, 0) { shape("M96,0 h26 l30,\(130 + more) h-86 Z", vertical(0, 130 + more, (0, white(0.26)), (1, white(0)))) }
        shape("M20,0 h14 l10,\(110 + more) h-44 Z", vertical(0, 110 + more, (0, white(0.16)), (1, white(0))))
        let grow = 1 + more / 160 * 0.5
        moved(side + 160 - 160 * grow, 160 + more - 160 * grow, grow) {
            circle(114, 100, 58, radial(114, 100, 58, nil, (0, rgb(0xFFE27A, 0.9)), (0.5, rgb(0xFFB300, 0.35)), (1, rgb(0xFFB300, 0))))
            art(open ? "WidgetChestOpen" : "WidgetChest", 115 - 56 * 0.92, 104 - 64 * 0.92, 112 * 0.92, 96 * 0.92)
        }
        shape("M0,\(131 + more) q30,-9 62,-4 t\(98 + side),-3 V\(h) H0 Z", rgb(0x5C0A35))
        moved(side, 0) { for (x, y, r) in [(144.0, 56.0, 3.4), (150, 42, 2.2), (136, 38, 2.6)] { bubble(x, y, r, 0.6) } }

        guard let shot else { return words(Words.noData, 16, 34, 19, .heavy, white(), w - 28) }
        guard shot.money != nil else { return words(shot.day.noMoney ?? Words.noData, 16, 32, 17, .heavy, white(), w - 28) }
        guard let pay else { return words(Words.noPayday, 16, 32, 17, .heavy, white(), w - 28) }
        if open {
            text(Words.paydayToday, 16, 28, 13, .semi, white())
            text(pay.unit, 16, 55, 25, .heavy, white(), most: w - 28)
        } else {
            let down = more * 0.35
            text(Words.payday, 16, 28, 13, .semi, white())
            text(pay.days, 14, 82 + down, 56, .heavy, white(), most: 72 + side)
            text(pay.unit, 16, 103 + down, 17, .bold, white())
        }
        text(pay.line, 16, 149 + more, 13, .bold, white(), most: w - 28, secret: true)
    }
}

/// Вид настроения: перелив фона, цвет букв, плашка и место рисунка из макета.
private struct Look {
    let from: Int
    let to: Int
    let ink: Tint
    let pill: Tint
    let x: Double
    let y: Double
    let k: Double

    static func of(_ mood: Mood) -> Look {
        switch mood {
        case .hello: return Look(from: 0x8BF3DE, to: 0x1BA79C, ink: rgb(0x03312C), pill: white(0.45), x: 164, y: 12, k: 0.84)
        case .train: return Look(from: 0xFFD84F, to: 0xFFA726, ink: rgb(0x3A2600), pill: white(0.4), x: 161, y: 12, k: 0.84)
        case .soon: return Look(from: 0x7FE3FF, to: 0x29A9EE, ink: rgb(0x062B45), pill: white(0.45), x: 164, y: 12, k: 0.84)
        case .rest: return Look(from: 0xFFB199, to: 0xFF7E8A, ink: rgb(0x4A0D1E), pill: white(0.4), x: 159, y: 8, k: 0.84)
        case .sleep: return Look(from: 0x4A3BB0, to: 0x17123F, ink: white(), pill: white(0.17), x: 172, y: 22, k: 0.84)
        case .win: return Look(from: 0x5BE08A, to: 0x17A25B, ink: rgb(0x03311A), pill: white(0.4), x: 166, y: 14, k: 0.8)
        }
    }
}

/// Те же «случайные» числа, что даёт `Random(seed)` в Kotlin: конфетти на iPhone и Android ложится одинаково.
private struct Dice {
    private var x: Int32, y: Int32, z: Int32 = 0, w: Int32 = 0, v: Int32, add: Int32

    init(_ seed: Int32) {
        x = seed
        y = seed >> 31
        v = ~seed
        add = (seed << 10) ^ Int32(bitPattern: UInt32(bitPattern: seed >> 31) >> 4)
        for _ in 0..<64 { _ = next() }
    }

    private mutating func next() -> Int32 {
        var t = x
        t ^= Int32(bitPattern: UInt32(bitPattern: t) >> 2)
        x = y
        y = z
        z = w
        w = v
        t = (t ^ (t << 1)) ^ v ^ (v << 4)
        v = t
        add = add &+ 362_437
        return t &+ add
    }

    /// От 0 до 1.
    mutating func part() -> Double { Double(UInt32(bitPattern: next()) >> 8) / 16_777_216 }

    /// Целое меньше `n` (здесь `n` — не степень двойки).
    mutating func below(_ n: Int32) -> Int {
        while true {
            let bits = Int32(bitPattern: UInt32(bitPattern: next()) >> 1)
            let value = bits % n
            if bits &- value &+ (n - 1) >= 0 { return Int(value) }
        }
    }
}
