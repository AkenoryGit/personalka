import SwiftUI
import UIKit
import WidgetKit

// Подставка для проверки виджетов на симуляторе iPhone (шаг 5.58): вместо «Персоналки» — без Kotlin, собирается за
// секунды вместе с кодом виджетов. Собирает её и командует ей `.github/scripts/widgets-iphone.py` через файлы в Documents:
//   frames.json   — положить кадры в общую папку и попросить виджеты перерисоваться;
//   states/*.json — нарисовать все виджеты по этим кадрам картинками в pictures/, обрезанные слова — в cut.txt;
//   opened.txt    — сюда пишется адрес, с которым виджет открыл приложение.

@main
struct HostApp: App {
    @State private var opened = "Подставка для виджетов"

    init() {
        // Не раньше, чем приложение поднимется: рисует оно несколько секунд.
        Task { @MainActor in Host.work() }
    }

    var body: some Scene {
        WindowGroup {
            Text(verbatim: opened).padding().onOpenURL { url in
                opened = url.absoluteString
                Host.write(url.absoluteString, "opened.txt")
            }
        }
    }
}

@MainActor
enum Host {
    static let folder = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]

    static func write(_ text: String, _ name: String) { try? text.write(to: folder.appendingPathComponent(name), atomically: true, encoding: .utf8) }

    static func work() {
        var said: [String] = []
        if let text = try? String(contentsOf: folder.appendingPathComponent("frames.json"), encoding: .utf8) {
            let store = UserDefaults(suiteName: Shared.group)
            store?.set(text, forKey: Shared.key)
            store?.synchronize()
            WidgetCenter.shared.reloadAllTimelines()
            let frames = Frames.read(text)
            said.append("кадров: \(frames?.entries.count ?? -1)")
            // Сколько рисунков просит каждый виджет и когда придёт за следующими.
            for kind in Kind.allCases {
                let plan = Plan(frames, kind, from: Date())
                said.append("\(kind.rawValue): \(plan.shots.count), снова через \(Int(plan.reload.timeIntervalSinceNow / 60)) мин")
            }
        }
        let states = (try? FileManager.default.contentsOfDirectory(at: folder.appendingPathComponent("states"), includingPropertiesForKeys: nil)) ?? []
        if !states.isEmpty { said.append("картинок: \(draw(states))") }
        write(said.joined(separator: "\n"), "done.txt")
    }

    /// Самый маленький и самый большой телефон: у них разные не только размеры, но и пропорции виджетов.
    private static let phones: [(name: String, small: Double, wide: Double, high: Double)] = [("se", 148, 321, 324), ("max", 170, 364, 382)]

    private static func draw(_ states: [URL]) -> Int {
        let out = folder.appendingPathComponent("pictures")
        try? FileManager.default.createDirectory(at: out, withIntermediateDirectories: true)
        var count = 0, cut: [String] = []
        func save(_ view: some View, _ w: Double, _ h: Double, _ dark: Bool, _ name: String) {
            let renderer = ImageRenderer(content: view.frame(width: w, height: h).environment(\.colorScheme, dark ? .dark : .light).environment(\.locale, Locale(identifier: "ru_RU")))
            renderer.scale = 2
            guard let data = renderer.uiImage?.pngData() else { return }
            try? data.write(to: out.appendingPathComponent("\(name).png"))
            count += 1
        }
        let now = Date()
        var shots: [(String, Shot?)] = states.sorted { $0.lastPathComponent < $1.lastPathComponent }.map { file in
            (file.deletingPathExtension().lastPathComponent, (try? String(contentsOf: file, encoding: .utf8)).flatMap(Frames.read)?.shots(from: now) { _, _ in false }.first)
        }
        // Даже пустой день даёт кадр. Иначе все картинки могут оказаться заглушками и пройти проверку.
        let unreadable = shots.filter { $0.1 == nil }.map { $0.0 }
        write(unreadable.joined(separator: "\n"), "unreadable.txt")
        shots.append(("nodata", nil))
        shots.append(("sample", Sample.shot(now)))
        for (state, shot) in shots {
            let entry = WidgetEntry(date: now, shot: shot)
            for phone in phones {
                for kind in Kind.allCases {
                    let wide = kind.unit.w > 200, large = kind == .large
                    let w = wide ? phone.wide : phone.small, h = large ? phone.high : phone.small
                    let name = "\(state)-\(kind.rawValue)-\(phone.name)"
                    let day = BoardView(kind: kind, entry: entry, part: .whole, dark: false)
                    cut += day.board(CGSize(width: w, height: h)).texts.filter { $0.text.hasSuffix("…") }.map { "\(name): \($0.text)" }
                    save(day, w, h, false, "\(name)-day")
                    save(BoardView(kind: kind, entry: entry, part: .whole, dark: true), w, h, true, "\(name)-night")
                    guard ["day", "evening", "win"].contains(state) else { continue }
                    save(BoardView(kind: kind, entry: entry, part: .whole, dark: true, bare: true).background(Color.black), w, h, true, "\(name)-bare")
                    save(BoardView(kind: kind, entry: entry, part: .whole, dark: true, bare: true, mono: true).background(Color.gray), w, h, true, "\(name)-mono")
                }
            }
            // Экран блокировки: места под значки — как у iPhone с экраном 393 × 852 и у iPhone SE.
            for (name, w, h, round) in [("393", 160.0, 72.0, 72.0), ("se", 141.0, 64.0, 64.0)] {
                save(LockNowView(family: .accessoryRectangular, entry: entry).background(Color.gray), w, h, true, "\(state)-lock-\(name)-rectangle")
                save(LockNowView(family: .accessoryCircular, entry: entry).background(Color.gray), round, round, true, "\(state)-lock-\(name)-circle")
                save(LockMonthView(entry: entry).background(Color.gray), round, round, true, "\(state)-lock-\(name)-month")
            }
            save(LockNowView(family: .accessoryInline, entry: entry).background(Color.gray), 260, 26, true, "\(state)-lock-393-line")
        }
        write(cut.joined(separator: "\n"), "cut.txt")
        return count
    }
}
