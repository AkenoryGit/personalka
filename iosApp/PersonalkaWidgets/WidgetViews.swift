import os
import SwiftUI
import UIKit
import WidgetKit

// Виджеты на экране iPhone (шаги 5.10 и 5.58). Что и где нарисовано, решает `WidgetBoard`; здесь — доска под размер и вид
// экрана, кадры по минутам, нажатия и экран блокировки.

struct WidgetEntry: TimelineEntry {
    let date: Date
    let shot: Shot?
}

/// Кадры из общей папки приложения и виджетов: приложение готовит их наперёд, iPhone показывает каждый в свою минуту.
struct Provider: TimelineProvider {
    let kind: Kind

    func placeholder(in context: Context) -> WidgetEntry { sample(Date()) }

    func getSnapshot(in context: Context, completion: @escaping (WidgetEntry) -> Void) {
        let now = Date()
        completion(context.isPreview ? sample(now) : WidgetEntry(date: now, shot: Saved.frames?.shots(from: now, same: kind.same).first))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<WidgetEntry>) -> Void) {
        let plan = Plan(Saved.frames, kind, from: Date(), most: Self.most)
        completion(Timeline(entries: plan.shots.map { WidgetEntry(date: $0.date, shot: $0.shot) }, policy: .after(plan.reload)))
    }

    private func sample(_ now: Date) -> WidgetEntry { WidgetEntry(date: now, shot: Sample.shot(now)) }

    /// Памяти осталось мало — кадров меньше, зато виджет обновится: за лишнее iPhone закрывает расширение, и виджеты
    /// замирают. Ноль — предела нет: так отвечает симулятор.
    private static var most: Int {
        let left = os_proc_available_memory() >> 20
        return left == 0 || left >= 12 ? Plan.most : left >= 7 ? Plan.most / 2 : Plan.most / 4
    }
}

/// Запись приложения. Виджеты просыпаются все сразу, а запись одна: читаем её один раз на всех.
private enum Saved {
    private static let lock = NSLock()
    private static var last: (text: String, frames: Frames?)?

    static var frames: Frames? {
        guard let text = UserDefaults(suiteName: Shared.group)?.string(forKey: Shared.key) else { return nil }
        lock.lock()
        defer { lock.unlock() }
        if let last, last.text == text { return last.frames }
        let frames = autoreleasepool { Frames.read(text) }
        last = (text, frames)
        return frames
    }
}

/// Ширины надписей. Одни и те же слова стоят в десятках кадров, а размер под место подбирается в несколько шагов: каждую
/// меряем один раз.
private enum Letters {
    private struct Word: Hashable {
        let text: String
        let size: Double
        let ink: Ink
    }

    private static let lock = NSLock()
    private static var known: [Word: Double] = [:]

    static func width(_ text: String, _ size: Double, _ ink: Ink) -> Double {
        let word = Word(text: text, size: size, ink: ink)
        lock.lock()
        defer { lock.unlock() }
        if let width = known[word] { return width }
        let width = autoreleasepool { NSAttributedString(string: text, attributes: [.font: UIFont.systemFont(ofSize: size, weight: ink.weight)]).size().width }
        if known.count >= 2000 { known = [:] }
        known[word] = width
        return width
    }
}

// MARK: Экран «Домой»

/// Виджет целиком. Обычно сцена — фон, слова — поверх него. Фон убран (экран-подставка, прозрачные и одноцветные
/// значки) — рисуем всё сами, без подложки.
struct HomeView: View {
    @Environment(\.colorScheme) private var scheme
    @Environment(\.widgetRenderingMode) private var mode
    @Environment(\.showsWidgetContainerBackground) private var backed
    let kind: Kind
    let entry: WidgetEntry

    private var whole: Bool { !backed || mode != .fullColor }

    var body: some View {
        if #available(iOS 17.0, *) {
            BoardView(kind: kind, entry: entry, part: whole ? .whole : .words, dark: scheme == .dark, bare: whole, mono: mode != .fullColor)
                .containerBackground(for: .widget) { SceneView(kind: kind, entry: entry) }
        } else {
            BoardView(kind: kind, entry: entry, part: .whole, dark: scheme == .dark)
        }
    }
}

/// Сцена за словами: день или ночь она узнаёт сама.
private struct SceneView: View {
    @Environment(\.colorScheme) private var scheme
    let kind: Kind
    let entry: WidgetEntry

    var body: some View { BoardView(kind: kind, entry: entry, part: .scene, dark: scheme == .dark) }
}

/// Доска виджета под то место, которое дал телефон: макет растёт целиком, лишнее по высоте или ширине достаётся рисунку.
struct BoardView: View {
    let kind: Kind
    let entry: WidgetEntry
    let part: WidgetBoard.Part
    let dark: Bool
    var bare = false
    var mono = false

    var body: some View {
        GeometryReader { place in content(board(place.size), scale(place.size)) }
    }

    private func scale(_ size: CGSize) -> Double { max(0.1, min(size.width / kind.unit.w, size.height / kind.unit.h)) }

    func board(_ size: CGSize) -> WidgetBoard {
        let scale = scale(size)
        // Буквы меряем в настоящем размере: у мелких просвет между ними шире.
        let board = WidgetBoard(w: size.width / scale, h: size.height / scale, dark: dark, bare: bare, mono: mono, now: entry.date, part: part) { text, size, ink in
            Letters.width(text, size * scale, ink) / scale
        }
        if board.w > 1, board.h > 1 { board.draw(kind, entry.shot) }
        return board
    }

    private func content(_ board: WidgetBoard, _ scale: Double) -> some View {
        ZStack {
            ForEach(Array(board.layers.enumerated()), id: \.offset) { LayerView(layer: $0.element, scale: scale, mono: mono) }
            if part != .scene {
                ForEach(Array(board.texts.enumerated()), id: \.offset) { WordView(text: $0.element, now: entry.date, scale: scale, mono: mono) }
                ForEach(Array(board.taps.enumerated()), id: \.offset) { TapView(tap: $0.element, scale: scale) }
            }
        }
    }
}

/// Рисунки лежат файлами, а не в каталоге Xcode: каталог держит каждый показанный рисунок распакованным, по мегабайту на
/// штуку, пока живёт расширение, — на десяти виджетах это треть всей памяти, которую даёт iPhone.
private enum Pictures {
    static func image(_ name: String) -> Image? {
        Bundle.main.path(forResource: name, ofType: "png", inDirectory: "Pictures").flatMap { UIImage(contentsOfFile: $0)?.cgImage }.map { Image(decorative: $0, scale: 1) }
    }
}

private struct LayerView: View {
    let layer: Layer
    let scale: Double
    let mono: Bool

    var body: some View {
        switch layer {
        case let .figures(list):
            Canvas { context, _ in
                context.scaleBy(x: scale, y: scale)
                for figure in list { context.paint(figure, mono) }
            }
        case let .picture(picture):
            if let clip = picture.clip {
                placed(picture).clipShape(Contour(outline: clip, scale: scale))
            } else {
                placed(picture)
            }
        }
    }

    @ViewBuilder
    private func placed(_ p: Picture) -> some View {
        if let image = Pictures.image(p.name) {
            drawn(image.resizable().interpolation(.high))
                .unredacted()
                .frame(width: p.w * scale, height: p.h * scale)
                .position(x: (p.x + p.w / 2) * scale, y: (p.y + p.h / 2) * scale)
        }
    }

    /// Одноцветный вид закрасил бы рисунок сплошным белым — просим оставить его серым.
    @ViewBuilder
    private func drawn(_ image: Image) -> some View {
        if #available(iOS 18.0, *) {
            image.widgetAccentedRenderingMode(.desaturated)
        } else {
            image
        }
    }
}

/// Надпись на своей строке. Отсчёт ведёт сам телефон, без новых кадров.
private struct WordView: View {
    @Environment(\.legibilityWeight) private var legibility
    let text: BoardText
    let now: Date
    let scale: Double
    let mono: Bool

    var body: some View {
        // Запас по краям: телефон округляет ширину букв.
        let spare = 4.0
        let wide = text.wide * scale + spare * 2
        let x = text.x * scale
        let left = text.side == .start ? x - spare : text.side == .center ? x - wide / 2 : x - wide + spare
        // Размер уже подобран доской, поэтому iPhone его не трогает: его собственная подгонка держит в памяти по шрифту на
        // каждую попытку. Нужна она, только когда в настройках телефона включён жирный шрифт: буквы шире. Отсчёту сжиматься
        // нельзя никогда: iOS 17 рисует его тогда самым мелким.
        let still = text.until == nil, bolder = legibility == .bold
        Color.clear.overlay(alignment: .topLeading) {
            words
                .font(.system(size: text.size * scale, weight: Font.Weight(text.ink)))
                .foregroundColor(Color(mono ? .white(text.tint.alpha) : text.tint))
                .lineLimit(1)
                .minimumScaleFactor(still && bolder ? 0.85 : 1)
                .fixedSize(horizontal: still && !bolder, vertical: false)
                .privacySensitive(text.secret)
                .multilineTextAlignment(text.side == .start ? .leading : text.side == .center ? .center : .trailing)
                .padding(.horizontal, spare)
                .frame(width: wide, alignment: text.side == .start ? .leading : text.side == .center ? .center : .trailing)
                .alignmentGuide(.top) { $0[.firstTextBaseline] - text.baseline * scale }
                .alignmentGuide(.leading) { _ in -left }
        }
    }

    private var words: Text {
        guard let until = text.until else { return Text(verbatim: text.text) }
        // Время вышло, а новый кадр ещё не показан — «0:00».
        let clock = Text(timerInterval: min(now, until)...until, countsDown: true).monospacedDigit()
        return text.text.isEmpty ? clock : Text(verbatim: text.text + "\u{00A0}") + clock
    }
}

/// Место нажатия большого виджета: у каждой строки — своя карточка.
private struct TapView: View {
    let tap: BoardTap
    let scale: Double

    var body: some View {
        Link(destination: Address.card(tap.id)) { Color.white.opacity(0.001).contentShape(Rectangle()) }
            .accessibilityLabel(tap.label)
            .frame(width: tap.w * scale, height: tap.h * scale)
            .position(x: (tap.x + tap.w / 2) * scale, y: (tap.y + tap.h / 2) * scale)
    }
}

/// Куда ведёт нажатие: карточка тренировки или «Главная».
enum Address {
    static let home = URL(string: "personalka://home")!

    static func card(_ id: String?) -> URL { id.flatMap { URL(string: "personalka://card/\($0)") } ?? home }
}

// MARK: Рисунок доски

private struct Contour: Shape {
    let outline: Outline
    let scale: Double

    func path(in rect: CGRect) -> Path { Path(outline).applying(CGAffineTransform(scaleX: scale, y: scale)) }
}

private extension Path {
    init(_ outline: Outline) {
        self.init()
        for step in outline.steps {
            switch step {
            case let .move(p): move(to: CGPoint(p))
            case let .line(p): addLine(to: CGPoint(p))
            case let .curve(a, b, p): addCurve(to: CGPoint(p), control1: CGPoint(a), control2: CGPoint(b))
            case .close: closeSubpath()
            }
        }
    }
}

private extension GraphicsContext {
    func paint(_ figure: Figure, _ mono: Bool) {
        var context = self
        if let clip = figure.clip { context.clip(to: Path(clip)) }
        var path = Path(figure.outline)
        let shading: Shading
        switch figure.paint {
        case let .flat(tint):
            shading = .color(Color(tint, mono))
        case let .linear(from, to, stops):
            shading = .linearGradient(gradient(stops, mono), startPoint: CGPoint(from), endPoint: CGPoint(to))
        case let .radial(at, rx, ry, stops):
            // Вытянутый перелив — круглый на растянутом листе: фигура сжимается обратно.
            let stretch = CGAffineTransform(translationX: at.x, y: at.y).scaledBy(x: 1, y: ry / rx).translatedBy(x: -at.x, y: -at.y)
            context.concatenate(stretch)
            path = path.applying(stretch.inverted())
            shading = .radialGradient(gradient(stops, mono), center: CGPoint(at), startRadius: 0, endRadius: rx)
        }
        guard let pen = figure.pen else { return context.fill(path, with: shading) }
        let style = StrokeStyle(lineWidth: pen.width, lineCap: pen.round ? .round : .butt, lineJoin: .round, dash: pen.dash.map { CGFloat($0) })
        context.stroke(pen.part < 1 ? path.trimmedPath(from: 0, to: pen.part) : path, with: shading, style: style)
    }
}

private func gradient(_ stops: [Stop], _ mono: Bool) -> Gradient {
    Gradient(stops: stops.map { Gradient.Stop(color: Color($0.tint, mono), location: $0.at) })
}

private extension Color {
    init(_ tint: Tint, _ mono: Bool = false) {
        let t = mono ? tint.mono : tint
        self.init(.sRGB, red: Double(t.hex >> 16 & 0xFF) / 255, green: Double(t.hex >> 8 & 0xFF) / 255, blue: Double(t.hex & 0xFF) / 255, opacity: t.alpha)
    }
}

private extension CGPoint {
    init(_ spot: Spot) { self.init(x: spot.x, y: spot.y) }
}

private extension Ink {
    var weight: UIFont.Weight { self == .medium ? .medium : self == .semi ? .semibold : self == .bold ? .bold : .heavy }
}

private extension Font.Weight {
    init(_ ink: Ink) { self = ink == .medium ? .medium : ink == .semi ? .semibold : ink == .bold ? .bold : .heavy }
}

// MARK: Экран блокировки

/// «Сейчас» на экране блокировки: строка у даты, прямоугольник и кружок. Имя скрыто, пока телефон заблокирован.
struct LockNowView: View {
    let family: WidgetFamily
    let entry: WidgetEntry

    var body: some View {
        switch family {
        case .accessoryInline: line
        case .accessoryCircular: circle
        default: rectangle
        }
    }

    private var shown: Frame? { entry.shot?.frame }

    /// Идущая, у которой отсчёт ещё не вышел: начало и конец.
    private var running: ClosedRange<Date>? {
        guard let f = shown, f.phase == .now, let start = f.start, let end = f.end, start < end else { return nil }
        return start...end
    }

    /// Вот-вот начнётся: сколько до начала.
    private var soon: ClosedRange<Date>? {
        guard running == nil, let start = shown?.clock.until, entry.date < start else { return nil }
        return entry.date...start
    }

    /// Строка у даты: без имени — его увидят все рядом.
    private var line: some View {
        Text(verbatim: shown.map { $0.id == nil ? $0.label : join($0.type, $0.lockTime) } ?? "Персоналка")
    }

    private var rectangle: some View {
        VStack(alignment: .leading, spacing: 0) {
            if let f = shown, let name = f.name {
                title(f)
                Text(verbatim: name).font(.headline).lineLimit(1).minimumScaleFactor(0.8).privacySensitive()
                Text(verbatim: join(f.type, f.lockCount)).font(.caption).lineLimit(1).minimumScaleFactor(0.8)
            } else if let f = shown {
                Text(verbatim: f.label).font(.headline).lineLimit(1)
                Text(verbatim: f.clock.sub ?? "").font(.caption).lineLimit(1).minimumScaleFactor(0.8)
            } else {
                Text(verbatim: Words.noData).font(.caption).lineLimit(1).minimumScaleFactor(0.8)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    @ViewBuilder
    private func title(_ f: Frame) -> some View {
        // Отсчёт iOS не ужимает, поэтому слова короткие.
        if let time = running ?? soon {
            (Text(verbatim: running == nil ? "До начала " : "До конца ") + Text(timerInterval: time, countsDown: true).monospacedDigit()).font(.caption.weight(.semibold)).lineLimit(1)
        } else {
            Text(verbatim: join(f.label, f.lockTime)).font(.caption.weight(.semibold)).lineLimit(1).minimumScaleFactor(0.8)
        }
    }

    /// Кружок: у идущей — сколько осталось, у следующей — когда начало, а перед самым началом — сколько до него.
    private var circle: some View {
        ZStack {
            AccessoryWidgetBackground()
            if let running {
                ProgressView(timerInterval: running, countsDown: true, label: { EmptyView() }, currentValueLabel: { EmptyView() }).progressViewStyle(.circular)
                left(running.upperBound)
            } else if let f = shown, let type = f.type, soon != nil || f.clock.big != nil {
                VStack(spacing: 0) {
                    Text(verbatim: type.components(separatedBy: " · ")[0]).font(.system(size: 10, weight: .semibold)).lineLimit(1).minimumScaleFactor(0.7)
                    if let soon { left(soon.upperBound) } else { Text(verbatim: f.clock.big ?? "").font(.system(size: 14, weight: .bold)).monospacedDigit() }
                }
                .padding(.horizontal, 4)
            } else {
                Image(systemName: "moon.zzz")
            }
        }
    }

    /// Отсчёт внутри кружка. Место — ровно по цифрам, как у виджетов экрана «Домой».
    private func left(_ until: Date) -> some View {
        let digits = WidgetBoard.digits(until, from: entry.date)
        let size = digits.count > 5 ? 10.5 : 14
        let wide = NSAttributedString(string: digits, attributes: [.font: UIFont.monospacedDigitSystemFont(ofSize: size, weight: .bold)]).size().width
        return Text(timerInterval: min(entry.date, until)...until, countsDown: true)
            .monospacedDigit().font(.system(size: size, weight: .bold)).lineLimit(1).multilineTextAlignment(.center).frame(width: wide + 1)
    }

    private func join(_ parts: String?...) -> String { parts.compactMap { $0 }.joined(separator: " · ") }
}

/// «Месяц» на экране блокировки: сколько плана сделано.
struct LockMonthView: View {
    let entry: WidgetEntry

    var body: some View {
        Gauge(value: Double(min(1000, entry.shot?.money?.done ?? 0)) / 1000) {
            Text(verbatim: Words.plan)
        } currentValueLabel: {
            Text(verbatim: entry.shot?.money?.percent?.replacingOccurrences(of: "\u{00A0}", with: "") ?? "—").privacySensitive()
        }
        .gaugeStyle(.accessoryCircular)
    }
}

/// Поля экрана блокировки — как у остальных значков: у досок поля свои, поэтому общие отключены.
@available(iOS 17.0, *)
private struct LockMargins: ViewModifier {
    @Environment(\.widgetContentMargins) private var margins

    func body(content: Content) -> some View {
        content.padding(margins).containerBackground(for: .widget) { Color.clear }
    }
}

private extension View {
    @ViewBuilder
    func onLockScreen() -> some View {
        if #available(iOS 17.0, *) { modifier(LockMargins()) } else { self }
    }
}

/// Виджет `kind` на своём месте: экран «Домой» или экран блокировки.
struct WidgetView: View {
    @Environment(\.widgetFamily) private var family
    let kind: Kind
    let entry: WidgetEntry

    var body: some View {
        content.widgetURL(Address.card(kind.card(entry.shot)))
    }

    @ViewBuilder
    private var content: some View {
        switch family {
        case .accessoryCircular where kind == .month: LockMonthView(entry: entry).onLockScreen()
        case .accessoryInline, .accessoryRectangular, .accessoryCircular: LockNowView(family: family, entry: entry).onLockScreen()
        default: HomeView(kind: kind, entry: entry)
        }
    }
}
