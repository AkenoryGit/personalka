import Foundation

/// Насыщенность надписи.
enum Ink: Int, CaseIterable {
    case medium = 500, semi = 600, bold = 700, heavy = 800
}

enum Side { case start, center, end }

/// Чем красят фигуру: цвет или перелив.
protocol Fill {
    var paint: Paint { get }
}

/// Цвет макета: `hex` без прозрачности и `alpha` от 0 до 1. `loud` — это и есть новость виджета (точка «сегодня»,
/// галочка, ход тренировки): в одноцветном он остаётся ярким.
struct Tint: Equatable, Fill {
    var hex: Int
    var alpha: Double
    var loud: Bool

    init(_ hex: Int, _ alpha: Double = 1, loud: Bool = false) {
        self.hex = hex
        self.alpha = alpha
        self.loud = loud
    }

    static func white(_ alpha: Double = 1) -> Tint { Tint(0xFFFFFF, alpha) }

    func clear(_ alpha: Double) -> Tint { Tint(hex, alpha, loud: loud) }

    var louder: Tint { Tint(hex, alpha, loud: true) }

    /// Насколько цвет светлый: 0 — чёрный, 1 — белый.
    var light: Double {
        (0.299 * Double(hex >> 16 & 0xFF) + 0.587 * Double(hex >> 8 & 0xFF) + 0.114 * Double(hex & 0xFF)) / 255
    }

    var paint: Paint { .flat(self) }
}

struct Spot: Equatable {
    var x: Double
    var y: Double

    init(_ x: Double, _ y: Double) {
        self.x = x
        self.y = y
    }
}

struct Stop: Equatable {
    let at: Double
    let tint: Tint
}

enum Paint: Equatable, Fill {
    case flat(Tint)
    case linear(Spot, Spot, [Stop])
    /// Середина, радиусы по ширине и по высоте.
    case radial(Spot, Double, Double, [Stop])

    var paint: Paint { self }
}

/// Сдвиг, размер и поворот части рисунка.
struct Turn {
    var a = 1.0, b = 0.0, c = 0.0, d = 1.0, x = 0.0, y = 0.0

    func callAsFunction(_ p: Spot) -> Spot { Spot(a * p.x + c * p.y + x, b * p.x + d * p.y + y) }

    /// Во сколько раз больше: части рисунка растут одинаково по ширине и высоте.
    var scale: Double { (a * a + b * b).squareRoot() }

    func moved(_ dx: Double, _ dy: Double, _ k: Double) -> Turn {
        let to = self(Spot(dx, dy))
        return Turn(a: a * k, b: b * k, c: c * k, d: d * k, x: to.x, y: to.y)
    }

    func turned(_ degrees: Double, _ px: Double, _ py: Double) -> Turn {
        let s = sin(degrees * .pi / 180), co = cos(degrees * .pi / 180)
        let to = self(Spot(px - px * co + py * s, py - px * s - py * co))
        return Turn(a: a * co + c * s, b: b * co + d * s, c: c * co - a * s, d: d * co - b * s, x: to.x, y: to.y)
    }
}

/// Контур фигуры: отрезки и кривые. Понимает запись SVG из макета.
struct Outline {
    enum Step {
        case move(Spot), line(Spot), curve(Spot, Spot, Spot), close
    }

    private(set) var steps: [Step] = []
    private var last = Spot(0, 0)
    private var first = Spot(0, 0)

    init() {}

    init(_ build: (inout Outline) -> Void) { build(&self) }

    mutating func move(_ x: Double, _ y: Double) {
        last = Spot(x, y)
        first = last
        steps.append(.move(last))
    }

    mutating func line(_ x: Double, _ y: Double) {
        last = Spot(x, y)
        steps.append(.line(last))
    }

    mutating func curve(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, _ x: Double, _ y: Double) {
        last = Spot(x, y)
        steps.append(.curve(Spot(x1, y1), Spot(x2, y2), last))
    }

    mutating func quad(_ cx: Double, _ cy: Double, _ x: Double, _ y: Double) {
        let from = last
        curve(from.x + (cx - from.x) * 2 / 3, from.y + (cy - from.y) * 2 / 3, x + (cx - x) * 2 / 3, y + (cy - y) * 2 / 3, x, y)
    }

    mutating func close() {
        last = first
        steps.append(.close)
    }

    /// Дуга вокруг (`cx`, `cy`): от угла `from` на `sweep` градусов. Карандаш уже стоит на её начале.
    mutating func arc(_ cx: Double, _ cy: Double, _ rx: Double, _ ry: Double, _ from: Double, _ sweep: Double) {
        let count = max(1, Int((abs(sweep) / 90).rounded(.up)))
        let part = sweep / Double(count) * .pi / 180
        let bend = 4 / 3 * tan(part / 4)
        var a = from * .pi / 180
        for _ in 0..<count {
            let b = a + part
            curve(cx + rx * (cos(a) - bend * sin(a)), cy + ry * (sin(a) + bend * cos(a)),
                  cx + rx * (cos(b) + bend * sin(b)), cy + ry * (sin(b) - bend * cos(b)),
                  cx + rx * cos(b), cy + ry * sin(b))
            a = b
        }
    }

    static func rounded(_ left: Double, _ top: Double, _ right: Double, _ bottom: Double, _ radius: Double) -> Outline {
        let r = max(0, min(radius, (right - left) / 2, (bottom - top) / 2))
        return Outline {
            $0.move(left + r, top)
            $0.line(right - r, top)
            if r > 0 { $0.arc(right - r, top + r, r, r, -90, 90) }
            $0.line(right, bottom - r)
            if r > 0 { $0.arc(right - r, bottom - r, r, r, 0, 90) }
            $0.line(left + r, bottom)
            if r > 0 { $0.arc(left + r, bottom - r, r, r, 90, 90) }
            $0.line(left, top + r)
            if r > 0 { $0.arc(left + r, top + r, r, r, 180, 90) }
            $0.close()
        }
    }

    static func circle(_ x: Double, _ y: Double, _ r: Double) -> Outline {
        Outline {
            $0.move(x + r, y)
            $0.arc(x, y, r, r, 0, 360)
            $0.close()
        }
    }

    func turned(_ turn: Turn) -> Outline {
        var out = self
        out.steps = steps.map {
            switch $0 {
            case let .move(p): return .move(turn(p))
            case let .line(p): return .line(turn(p))
            case let .curve(a, b, p): return .curve(turn(a), turn(b), turn(p))
            case .close: return .close
            }
        }
        return out
    }

    // MARK: Запись SVG: M L H V Q T C A Z, большие и маленькие

    init(svg: String) {
        var command: Character?
        var numbers: [Double] = []
        var word = ""
        var bend: Spot?

        func number() {
            if let n = Double(word) { numbers.append(n) }
            word = ""
        }

        for ch in svg + "Z" {
            if ch.isLetter, !(ch == "e" && !word.isEmpty) {
                number()
                if let c = command { run(c, numbers, &bend) }
                numbers = []
                command = ch
            } else if ch == " " || ch == "," {
                number()
            } else if (ch == "-" && !word.hasSuffix("e")) || (ch == "." && word.contains(".")) {
                number()
                word = String(ch)
            } else {
                word.append(ch)
            }
        }
        // Последний «Z» добавлен, чтобы сработала предыдущая команда; сам он ничего не рисует.
    }

    private mutating func run(_ command: Character, _ n: [Double], _ bend: inout Spot?) {
        let relative = command.isLowercase
        let size = ["M": 2, "L": 2, "H": 1, "V": 1, "Q": 4, "T": 2, "C": 6, "A": 7][command.uppercased()] ?? 0
        guard size > 0 else {
            bend = nil
            return close()
        }
        for i in stride(from: 0, to: n.count - size + 1, by: size) {
            let dx = relative ? last.x : 0, dy = relative ? last.y : 0
            var next: Spot?
            switch command.uppercased() {
            case "M" where i == 0: move(n[i] + dx, n[i + 1] + dy)
            case "M", "L": line(n[i] + dx, n[i + 1] + dy)
            case "H": line(n[i] + dx, last.y)
            case "V": line(last.x, n[i] + dy)
            case "Q":
                next = Spot(n[i] + dx, n[i + 1] + dy)
                quad(n[i] + dx, n[i + 1] + dy, n[i + 2] + dx, n[i + 3] + dy)
            case "T":
                let c = bend.map { Spot(2 * last.x - $0.x, 2 * last.y - $0.y) } ?? last
                next = c
                quad(c.x, c.y, n[i] + dx, n[i + 1] + dy)
            case "C": curve(n[i] + dx, n[i + 1] + dy, n[i + 2] + dx, n[i + 3] + dy, n[i + 4] + dx, n[i + 5] + dy)
            default: arc(to: Spot(n[i + 5] + dx, n[i + 6] + dy), n[i], n[i + 1], large: n[i + 3] != 0, clockwise: n[i + 4] != 0)
            }
            bend = next
        }
    }

    /// Дуга SVG: по двум точкам и радиусам, без наклона.
    private mutating func arc(to p: Spot, _ rx: Double, _ ry: Double, large: Bool, clockwise: Bool) {
        let hx = (last.x - p.x) / 2 / rx, hy = (last.y - p.y) / 2 / ry
        let half = hx * hx + hy * hy
        guard half > 0 else { return }
        // Радиус мал для этих точек — растёт до нужного.
        let grow = max(1, half.squareRoot())
        let k = (large == clockwise ? -1 : 1) * max(0, grow * grow / half - 1).squareRoot()
        let cx = k * hy, cy = -k * hx
        let from = atan2(hy - cy, hx - cx), to = atan2(-hy - cy, -hx - cx)
        var sweep = (to - from) * 180 / .pi
        if clockwise, sweep < 0 { sweep += 360 }
        if !clockwise, sweep > 0 { sweep -= 360 }
        arc((last.x + p.x) / 2 + cx * rx, (last.y + p.y) / 2 + cy * ry, rx * grow, ry * grow, from * 180 / .pi, sweep)
        last = p
    }
}

/// Фигура: контур и краска; `width` — это линия такой толщины.
struct Figure {
    struct Pen {
        var width: Double
        var round: Bool
        var dash: [Double]
        /// Какую часть линии провести: от начала, 0…1.
        var part: Double
    }

    var outline: Outline
    var paint: Paint
    var pen: Pen?
    var clip: Outline?
}

/// Рисунок из папки `Pictures` на своём месте; `clip` — видна только эта часть.
struct Picture {
    let name: String
    let x: Double, y: Double, w: Double, h: Double
    var clip: Outline?
}

enum Layer {
    case figures([Figure])
    case picture(Picture)
}

/// Надпись поверх рисунка: `x` и `baseline` — единицы макета. `until` — отсчёт до этой минуты, секунды ведёт телефон.
struct BoardText {
    let text: String
    let until: Date?
    let x: Double
    let baseline: Double
    let size: Double
    let ink: Ink
    let side: Side
    let tint: Tint
    /// Ширина места под надпись.
    let wide: Double
    /// Имя или деньги: пока телефон заблокирован (подставка, «Сегодня» у экрана блокировки), iPhone их закрывает.
    var secret = false
}

/// Место нажатия: у строк большого виджета — своя карточка.
struct BoardTap {
    let x: Double, y: Double, w: Double, h: Double
    let id: String
    let label: String
}

/// Доска виджета (шаг 5.58) — близнец `WidgetBoard.kt` на Android. Всё — в единицах макета (`docs/mockups/widgets`):
/// средний 340 × 160, маленький 160 × 160, большой 340 × 380; виджет выше или шире — `h` и `w` больше, лишнее место
/// занимает рисунок. Доска только записывает, что и где: рисует `WidgetViews.swift`, поэтому её можно проверить без Mac
/// (`iosApp/tools/widgets`).
final class WidgetBoard {
    /// Что записать: рисунок и надписи телефон иногда просит отдельно, рисунок — самая тяжёлая часть.
    enum Part { case scene, words, whole }

    let w: Double
    let h: Double
    let dark: Bool
    /// Система убрала фон (экран-подставка, прозрачные и одноцветные значки): рисуем без подложки, буквы — белые.
    let bare: Bool
    /// Одноцветный или прозрачный: от цвета остаётся только прозрачность, поэтому сквозь фигуры всё видно.
    let mono: Bool
    let now: Date
    private let part: Part
    private let measure: (String, Double, Ink) -> Double

    private(set) var layers: [Layer] = []
    private(set) var texts: [BoardText] = []
    private(set) var taps: [BoardTap] = []
    private var turn = Turn()
    private var clip: Outline?

    init(w: Double, h: Double, dark: Bool, bare: Bool, mono: Bool, now: Date, part: Part = .whole, measure: @escaping (String, Double, Ink) -> Double) {
        self.w = w
        self.h = h
        self.dark = dark || bare || mono
        self.bare = bare || mono
        self.mono = mono
        self.now = now
        self.part = part
        self.measure = measure
    }

    // MARK: Фигуры

    private func add(_ outline: Outline, _ fill: Fill, _ pen: Figure.Pen? = nil) {
        guard part != .words else { return }
        let k = turn.scale
        let paint: Paint
        switch fill.paint {
        case let .flat(tint): paint = .flat(tint)
        case let .linear(a, b, stops): paint = .linear(turn(a), turn(b), stops)
        case let .radial(at, rx, ry, stops): paint = .radial(turn(at), rx * k, ry * k, stops)
        }
        let line = pen.map { Figure.Pen(width: $0.width * k, round: $0.round, dash: $0.dash.map { $0 * k }, part: $0.part) }
        let figure = Figure(outline: outline.turned(turn), paint: paint, pen: line, clip: clip)
        if case var .figures(list)? = layers.last {
            layers.removeLast()
            list.append(figure)
            layers.append(.figures(list))
        } else {
            layers.append(.figures([figure]))
        }
    }

    func rect(_ left: Double, _ top: Double, _ right: Double, _ bottom: Double, _ fill: Fill, _ radius: Double = 0) {
        add(.rounded(left, top, right, bottom, radius), fill)
    }

    func circle(_ x: Double, _ y: Double, _ r: Double, _ fill: Fill) { add(.circle(x, y, r), fill) }

    func ring(_ x: Double, _ y: Double, _ r: Double, _ fill: Fill, _ width: Double) { stroke(.circle(x, y, r), width, fill) }

    func shape(_ outline: Outline, _ fill: Fill) { add(outline, fill) }

    func shape(_ svg: String, _ fill: Fill) { if part != .words { add(Outline(svg: svg), fill) } }

    func stroke(_ outline: Outline, _ width: Double, _ fill: Fill, dash: [Double] = [], round: Bool = true, part: Double = 1) {
        add(outline, fill, Figure.Pen(width: width, round: round, dash: dash, part: part))
    }

    func stroke(_ svg: String, _ width: Double, _ fill: Fill) { if part != .words { stroke(Outline(svg: svg), width, fill) } }

    func line(_ x0: Double, _ y0: Double, _ x1: Double, _ y1: Double, _ width: Double, _ fill: Fill, dash: [Double] = [], round: Bool = true) {
        stroke(Outline { $0.move(x0, y0); $0.line(x1, y1) }, width, fill, dash: dash, round: round)
    }

    /// Волна во всю ширину: гребень на высоте `y`, вниз — до `bottom`; без него — только линия.
    func wave(_ y: Double, _ amp: Double, _ length: Double, _ phase: Double = 0, bottom: Double?) -> Outline {
        Outline {
            let from = -length * 2 + phase
            var x = from
            $0.move(x, y)
            for i in 0..<(Int(w / length) + 4) * 2 {
                $0.quad(x + length / 4, y + (i % 2 == 0 ? -amp : amp), x + length / 2, y)
                x += length / 2
            }
            if let bottom {
                $0.line(x, bottom)
                $0.line(from, bottom)
                $0.close()
            }
        }
    }

    // MARK: Переливы

    func vertical(_ y0: Double, _ y1: Double, _ stops: (Double, Tint)...) -> Paint { gradient(0, y0, 0, y1, stops) }

    func linear(_ x0: Double, _ y0: Double, _ x1: Double, _ y1: Double, _ stops: (Double, Tint)...) -> Paint { gradient(x0, y0, x1, y1, stops) }

    private func gradient(_ x0: Double, _ y0: Double, _ x1: Double, _ y1: Double, _ stops: [(Double, Tint)]) -> Paint {
        .linear(Spot(x0, y0), Spot(x1, y1), stops.map { Stop(at: $0.0, tint: $0.1) })
    }

    /// Из верхнего левого угла в нижний правый, на весь виджет. Полосы идут вдоль другой диагонали, как у растянутого
    /// квадрата, поэтому конец линии перелива — не угол, а точка, где та же полоса пересекает её под прямым углом.
    func diagonal(_ from: Tint, _ to: Tint, _ right: Double = 1) -> Paint {
        let gx = right / w / (right * right + 1), gy = 1 / h / (right * right + 1)
        let k = gx * gx + gy * gy
        return linear(0, 0, gx / k, gy / k, (0, from), (1, to))
    }

    func radial(_ x: Double, _ y: Double, _ r: Double, _ ry: Double? = nil, _ stops: (Double, Tint)...) -> Paint {
        .radial(Spot(x, y), r, ry ?? r, stops.map { Stop(at: $0.0, tint: $0.1) })
    }

    // MARK: Рисунки: Тюля по настроениям, пловец, сундук (docs/mockups/widgets/src/art.py)

    /// Тюля в своих координатах 200 × 200: (`x`, `y`) — левый верхний угол, `k` — масштаб.
    func seal(_ name: String, _ x: Double, _ y: Double, _ k: Double) { art(name, x - 20 * k, y - 20 * k, 240 * k, 240 * k) }

    func art(_ name: String, _ x: Double, _ y: Double, _ width: Double, _ height: Double) {
        guard part != .words else { return }
        let at = turn(Spot(x, y)), k = turn.scale
        layers.append(.picture(Picture(name: name, x: at.x, y: at.y, w: width * k, h: height * k, clip: clip)))
    }

    func bubble(_ x: Double, _ y: Double, _ r: Double, _ edge: Double = 0.5) {
        circle(x, y, r, Tint.white(0.14))
        ring(x, y, r, Tint.white(edge), 1.2)
        circle(x - r * 0.35, y - r * 0.35, r * 0.22, Tint.white(0.9))
    }

    /// Сдвинуть и увеличить часть рисунка: внутри — снова координаты макета.
    func moved(_ dx: Double, _ dy: Double, _ k: Double = 1, _ draw: () -> Void) {
        let before = turn
        turn = turn.moved(dx, dy, k)
        draw()
        turn = before
    }

    /// Повернуть часть рисунка вокруг точки.
    func turned(_ degrees: Double, _ x: Double, _ y: Double, _ draw: () -> Void) {
        let before = turn
        turn = turn.turned(degrees, x, y)
        draw()
        turn = before
    }

    /// Что ниже `y`, скрыто водой или ступенью. В одноцветном сквозь них всё видно — там рисунок просто обрывается.
    func above(_ y: Double, _ draw: () -> Void) {
        if mono { inside(.rounded(-w, -h * 2, w * 2, y, 0), draw) } else { draw() }
    }

    /// Рисовать только внутри контура.
    func inside(_ outline: Outline, _ draw: () -> Void) {
        clip = outline.turned(turn)
        draw()
        clip = nil
    }

    // MARK: Надписи

    /// Надпись на строке `y`. Шире `most` — мельче, но не меньше `least` от своего размера, дальше — с многоточием.
    /// `solid` — под буквами своя фигура, а не фон: их цвет не меняется. `secret` — имя или деньги. Возвращает ширину.
    @discardableResult
    func text(_ s: String?, _ x: Double, _ y: Double, _ size: Double, _ ink: Ink, _ tint: Tint, _ side: Side = .start, most: Double = .infinity, least: Double = 0.78, solid: Bool = false, secret: Bool = false) -> Double {
        guard let s, !s.isEmpty else { return 0 }
        let fit = fitting(s, size, ink, most, least: size * least)
        let shown = width(s, fit, ink) <= most + 0.5 ? s : cut(s, fit, ink, most)
        let wide = width(shown, fit, ink)
        texts.append(BoardText(text: shown, until: nil, x: x, baseline: y, size: fit, ink: ink, side: side, tint: solid ? tint : letters(tint), wide: wide, secret: secret))
        return wide
    }

    /// Размер, с которым надпись умещается в `most`. Чем мельче буквы, тем шире между ними просвет — за один шаг не
    /// угадать. Шаг — четверть точки: на каждый новый размер телефон заводит в памяти свой шрифт.
    private func fitting(_ s: String, _ size: Double, _ ink: Ink, _ most: Double, least: Double = 0) -> Double {
        var fit = size
        for _ in 0..<8 {
            let full = width(s, fit, ink)
            guard full > most, fit > least else { break }
            fit = max(least, (fit * most / full * 4).rounded(.down) / 4)
        }
        return fit
    }

    private func cut(_ s: String, _ size: Double, _ ink: Ink, _ most: Double) -> String {
        var short = s
        while !short.isEmpty, width(short + "…", size, ink) > most { short.removeLast() }
        return short.trimmingCharacters(in: .whitespaces) + "…"
    }

    /// Отсчёт до `until`: крупный. Больше часа — «1:12:30», поэтому мельче. Возвращает ширину.
    @discardableResult
    func countdown(_ until: Date, _ x: Double, _ y: Double, _ size: Double, _ tint: Tint, _ side: Side, most: Double) -> Double {
        let fit = fitting(widest(until), size, .heavy, most)
        let wide = width(widest(until), fit, .heavy)
        texts.append(BoardText(text: "", until: until, x: x, baseline: y, size: fit, ink: .heavy, side: side, tint: letters(tint), wide: wide))
        return wide
    }

    /// Плашка: у `.end` `x` — правый край.
    func pill(_ s: String?, _ x: Double, _ y: Double, _ size: Double, _ tint: Tint, _ back: Tint, _ pad: Double = 10, _ ink: Ink = .semi, _ side: Side = .start, most: Double = .infinity, secret: Bool = false) {
        guard let s, !s.isEmpty else { return }
        let fit = fitting(s, size, ink, most - pad * 2)
        let wide = width(s, fit, ink) + pad * 2
        let left = side == .end ? x - wide : x
        rect(left, y, left + wide, y + size + 11, plate(back), (size + 11) / 2)
        text(s, left + wide / 2, y + (size + 11) / 2 + fit * 0.355, fit, ink, tint, .center, secret: secret)
    }

    /// Плашка «через 9:42»: слово и отсчёт.
    func pillCountdown(_ word: String, _ until: Date, _ x: Double, _ y: Double, _ size: Double, _ tint: Tint, _ back: Tint, _ pad: Double) {
        let wide = width(word + "\u{00A0}" + widest(until), size, .semi)
        rect(x, y, x + wide + pad * 2, y + size + 11, plate(back), (size + 11) / 2)
        texts.append(BoardText(text: word, until: until, x: x + pad + wide / 2, baseline: y + (size + 11) / 2 + size * 0.355, size: size, ink: .semi, side: .center, tint: letters(tint), wide: wide))
    }

    /// Две строки вместо одной, если `s` не помещается в `most`: «Зарплата ещё» и «не настроена».
    func words(_ s: String, _ x: Double, _ y: Double, _ size: Double, _ ink: Ink, _ tint: Tint, _ most: Double, _ side: Side = .start, step: Double? = nil, secret: Bool = false) {
        let list = s.split(separator: " ").map(String.init)
        let halves = (1..<max(1, list.count)).map { (list[..<$0].joined(separator: " "), list[$0...].joined(separator: " ")) }
        let best = halves.min { max(width($0.0, size, ink), width($0.1, size, ink)) < max(width($1.0, size, ink), width($1.1, size, ink)) }
        guard let best, width(s, size, ink) > most else {
            text(s, x, y, size, ink, tint, side, most: most, least: 0.6, secret: secret)
            return
        }
        text(best.0, x, y, size, ink, tint, side, most: most, least: 0.6, secret: secret)
        text(best.1, x, y + (step ?? size * 1.18), size, ink, tint, side, most: most, least: 0.6, secret: secret)
    }

    func tap(_ left: Double, _ top: Double, _ right: Double, _ bottom: Double, _ id: String, _ label: String) {
        taps.append(BoardTap(x: left, y: top, w: right - left, h: bottom - top, id: id, label: label))
    }

    func width(_ s: String, _ size: Double, _ ink: Ink) -> Double { measure(s, size, ink) }

    private func widest(_ until: Date) -> String { Self.digits(until, from: now) }

    /// Место под отсчёт: телефон пишет «25:42», больше часа — «1:12:30», в последние десять минут — «7:16». Ровно по
    /// цифрам: в месте пошире iOS сдвигает их вправо.
    static func digits(_ until: Date, from now: Date) -> String {
        let left = until.timeIntervalSince(now)
        return left >= 3600 ? "0:00:00" : left >= 600 ? "00:00" : "0:00"
    }

    /// Без фона тёмные буквы не видны: белые с той же прозрачностью.
    private func letters(_ tint: Tint) -> Tint { bare && tint.light < 0.5 ? .white(tint.alpha) : tint }

    /// Без фона плашка — полупрозрачная белая, чтобы белые буквы на ней читались.
    private func plate(_ tint: Tint) -> Tint { bare ? .white(0.22) : tint }
}

/// Виджеты по именам `kind`: они уже стоят на экранах людей, поэтому не меняются.
enum Kind: String, CaseIterable {
    case large, money, now, month, pool, lane, tyulya, bonus, day, payday

    var id: String { "personalka.\(rawValue)" }

    /// Размер макета. У большого высота — наименьшая, при которой видны две тренировки «дальше».
    var unit: (w: Double, h: Double) {
        switch self {
        case .large: return (340, 346)
        case .money, .pool, .lane, .tyulya: return (340, 160)
        default: return (160, 160)
        }
    }

    /// В этом виджете оба кадра выглядят одинаково: второй не нужен.
    func same(_ a: Shot, _ b: Shot) -> Bool {
        let x = a.frame, y = b.frame
        guard x.d == y.d else { return false }
        switch self {
        case .money, .month, .pool, .bonus, .payday: return true
        case .now: return x.id == y.id && x.clock == y.clock && x.progress == y.progress && x.label == y.label && x.lockTime == y.lockTime && x.lockCount == y.lockCount
        case .lane: return x.id == y.id && x.phase == y.phase && x.lane == y.lane
        case .tyulya: return x.id == y.id && x.mascot == y.mascot
        // Солнце за четверть часа сдвигается на пару точек.
        case .day: return x.today == y.today && x.strip == y.strip && y.min - x.min < 15
        case .large: return false
        }
    }

    /// Между кадрами сменилось главное: сама тренировка, день или число цифр у отсчёта. Остальное — ход полоски, пловца и
    /// солнца.
    func news(_ a: Shot, _ b: Shot) -> Bool {
        let x = a.frame, y = b.frame
        return x.d != y.d || x.id != y.id || x.phase != y.phase || x.mascot.mood != y.mascot.mood || digits(a) != digits(b)
    }

    private func digits(_ shot: Shot) -> String? { until(shot).map { WidgetBoard.digits($0, from: shot.frame.t) } }

    /// Докуда в этом виджете идёт отсчёт; `nil` — его нет.
    func until(_ shot: Shot) -> Date? {
        switch self {
        case .now, .large: return shot.frame.clock.until
        case .tyulya: return shot.frame.mascot.until
        default: return nil
        }
    }

    /// Какую карточку открывает нажатие; `nil` — «Главную».
    func card(_ shot: Shot?) -> String? {
        guard let f = shot?.frame else { return nil }
        switch self {
        case .now, .lane: return f.id
        // Тюля говорит про весь день: карточка — если речь о сегодняшней тренировке.
        case .tyulya: return f.phase == .now || f.phase == .next ? f.id : nil
        default: return nil
        }
    }
}

/// Что покажет один виджет: кадры по минутам (без кадра — «Откройте Персоналку») и когда спросить следующие.
struct Plan {
    /// Больше за один раз не готовим: у всех виджетов вместе — 30 МБ памяти, а кадр — отдельный рисунок, днём и ночью.
    static let most = 24

    let shots: [(date: Date, shot: Shot?)]
    let reload: Date

    init(_ frames: Frames?, _ kind: Kind, from now: Date, most: Int = Plan.most) {
        let list = Plan.counted(frames?.shots(from: now, same: kind.same) ?? [], kind)
        guard let last = list.last else {
            shots = [(now, nil)]
            reload = now.addingTimeInterval(3600)
            return
        }
        let end = frames?.till ?? last.frame.t.addingTimeInterval(86_400)
        guard list.count > most else {
            shots = list.map { ($0.frame.t, $0) } + [(end, nil)]
            reload = end.addingTimeInterval(3600)
            return
        }
        // Ближние кадры — все, на час с лишним. Дальние — только с новой тренировкой: телефон приходит за следующими не
        // минута в минуту, а иногда и через несколько часов.
        let near = most * 2 / 3
        var kept = Array(list.prefix(near))
        for shot in list.dropFirst(near) where kept.count < most && kind.news(kept[kept.count - 1], shot) { kept.append(shot) }
        shots = kept.map { ($0.frame.t, $0) } + (kept.count < most ? [(end, nil)] : [])
        reload = list[near * 3 / 4].frame.t
    }

    /// «10:00» → «9:59», «1:00:00» → «59:59»: цифр меньше, а место под них кадр меряет один раз — с этой секунды нужен
    /// новый. Кадр, который и так начинался ровно с «10:00», просто приходит секундой позже.
    private static func counted(_ list: [Shot], _ kind: Kind) -> [Shot] {
        list.enumerated().flatMap { i, shot -> [Shot] in
            guard let until = kind.until(shot) else { return [shot] }
            let start = shot.frame.t, next = i + 1 < list.count ? list[i + 1].frame.t : .distantFuture
            let turns = [3599.0, 599].map { until.addingTimeInterval(-$0) }.filter { $0 > start && $0 < next }
            let late = i > 0 && turns.first.map { $0.timeIntervalSince(start) <= 1 } == true
            return (late ? [] : [shot]) + turns.map(shot.from)
        }
    }
}

extension WidgetBoard {
    func draw(_ kind: Kind, _ shot: Shot?) {
        switch kind {
        case .large: large(shot)
        case .money: medium(shot)
        case .now: now(shot)
        case .month: month(shot)
        case .pool: pool(shot)
        case .lane: lane(shot)
        case .tyulya: tyulya(shot)
        case .bonus: bonus(shot)
        case .day: day(shot)
        case .payday: payday(shot)
        }
    }
}

extension Tint {
    /// Одноцветные и прозрачные виджеты: система оставляет от цвета только прозрачность. Светлое — заметнее, тёмное —
    /// бледнее, но не громче букв поверх него.
    var mono: Tint { .white(loud ? alpha : alpha * (0.1 + 0.6 * light * light)) }
}
