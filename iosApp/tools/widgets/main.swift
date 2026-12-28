import Foundation

// Виджеты iPhone картинками без Mac (шаг 5.58): кадры из `WidgetFramesTest` → доска виджета → SVG. Запускает `run.py`.
// Аргументы: <папка кадров> <ширины букв .json> <папка Assets.xcassets> <куда>

let args = CommandLine.arguments
/// Ширины букв шрифта в долях размера: насыщенность → буква → ширина.
let widths = try JSONDecoder().decode([String: [String: Double]].self, from: Data(contentsOf: URL(fileURLWithPath: args[2])))

func measure(_ s: String, _ size: Double, _ ink: Ink) -> Double {
    s.reduce(0) { $0 + (widths["\(ink.rawValue)"]?[String($1)] ?? 0.6) } * size
}

func number(_ v: Double) -> String { String(format: "%.3f", v) }

func css(_ t: Tint) -> String { String(format: "#%06X", t.hex) }

/// Как система красит одноцветные и прозрачные значки: остаётся только прозрачность.
func plain(_ t: Tint, _ mono: Bool) -> Tint { mono ? t.mono : t }

final class Page {
    var defs = ""
    var body = ""
    var count = 0
    let mono: Bool

    init(mono: Bool) { self.mono = mono }

    func id(_ make: (String) -> String) -> String {
        count += 1
        defs += make("i\(count)")
        return "url(#i\(count))"
    }

    func paint(_ p: Paint) -> (String, Double) {
        func stops(_ list: [Stop]) -> String {
            list.map { "<stop offset=\"\(number($0.at))\" stop-color=\"\(css(plain($0.tint, mono)))\" stop-opacity=\"\(number(plain($0.tint, mono).alpha))\"/>" }.joined()
        }
        switch p {
        case let .flat(t): return (css(plain(t, mono)), plain(t, mono).alpha)
        case let .linear(a, b, list):
            return (id { "<linearGradient id=\"\($0)\" gradientUnits=\"userSpaceOnUse\" x1=\"\(number(a.x))\" y1=\"\(number(a.y))\" x2=\"\(number(b.x))\" y2=\"\(number(b.y))\">\(stops(list))</linearGradient>" }, 1)
        case let .radial(at, rx, ry, list):
            return (id { "<radialGradient id=\"\($0)\" gradientUnits=\"userSpaceOnUse\" cx=\"0\" cy=\"0\" r=\"1\" gradientTransform=\"translate(\(number(at.x)) \(number(at.y))) scale(\(number(rx)) \(number(ry)))\">\(stops(list))</radialGradient>" }, 1)
        }
    }

    func path(_ o: Outline) -> String {
        o.steps.map {
            switch $0 {
            case let .move(p): return "M\(number(p.x)) \(number(p.y))"
            case let .line(p): return "L\(number(p.x)) \(number(p.y))"
            case let .curve(a, b, p): return "C\(number(a.x)) \(number(a.y)) \(number(b.x)) \(number(b.y)) \(number(p.x)) \(number(p.y))"
            case .close: return "Z"
            }
        }.joined()
    }

    func figure(_ f: Figure) {
        let (color, alpha) = paint(f.paint)
        let clip = f.clip.map { outline in " clip-path=\"\(id { "<clipPath id=\"\($0)\"><path d=\"\(path(outline))\"/></clipPath>" })\"" } ?? ""
        if let pen = f.pen {
            var dash = pen.dash.map(number).joined(separator: " ")
            if pen.part < 1 { dash = "\(pen.part) 2" }
            body += "<path d=\"\(path(f.outline))\"\(clip) fill=\"none\" stroke=\"\(color)\" stroke-opacity=\"\(number(alpha))\" stroke-width=\"\(number(pen.width))\" stroke-linejoin=\"round\" stroke-linecap=\"\(pen.round ? "round" : "butt")\"\(dash.isEmpty ? "" : " stroke-dasharray=\"\(dash)\"")\(pen.part < 1 ? " pathLength=\"1\"" : "")/>"
        } else {
            body += "<path d=\"\(path(f.outline))\"\(clip) fill=\"\(color)\" fill-opacity=\"\(number(alpha))\"/>"
        }
    }

    func text(_ t: BoardText, _ now: Date) {
        let left = t.until.map { max(0, Int($0.timeIntervalSince(now).rounded(.up))) }
        let clock = left.map { $0 >= 3600 ? String(format: "%d:%02d:%02d", $0 / 3600, $0 / 60 % 60, $0 % 60) : String(format: "%d:%02d", $0 / 60, $0 % 60) }
        let shown = [t.text, clock ?? ""].filter { !$0.isEmpty }.joined(separator: "\u{00A0}").replacingOccurrences(of: "&", with: "&amp;").replacingOccurrences(of: "<", with: "&lt;")
        let anchor = ["start", "middle", "end"][t.side == .start ? 0 : t.side == .center ? 1 : 2]
        let tint = plain(t.tint, mono)
        body += "<text x=\"\(number(t.x))\" y=\"\(number(t.baseline))\" font-size=\"\(number(t.size))\" font-weight=\"\(t.ink.rawValue)\" text-anchor=\"\(anchor)\" fill=\"\(css(mono ? .white(tint.alpha) : tint))\" fill-opacity=\"\(number(mono ? t.tint.alpha : tint.alpha))\"\(t.until == nil ? "" : " class=\"clock\"")>\(shown)</text>"
    }
}

let sizes: [Kind: (Double, Double)] = [.large: (340, 357), .money: (340, 160), .pool: (340, 160), .lane: (340, 160), .tyulya: (340, 160)]
let files = try FileManager.default.contentsOfDirectory(atPath: args[1]).filter { $0.hasSuffix(".json") }.sorted()

// «nodata» — приложение ещё не открывали, «sample» — пример из списка виджетов iPhone.
for file in files + ["nodata", "sample"] {
    let state = file.replacingOccurrences(of: ".json", with: "")
    let shot = file == "nodata" ? nil : file == "sample" ? Sample.shot(Date(timeIntervalSince1970: 1_798_439_040)) : try Frames.read(String(contentsOfFile: "\(args[1])/\(file)", encoding: .utf8)).flatMap { frames in frames.entries.first.map { first in frames.shots(from: first.t) { _, _ in false }[0] } }
    if shot == nil, file != "nodata" { fatalError("Не читается \(file)") }
    for kind in Kind.allCases {
        var looks: [(String, Bool, Bool, Bool, Double, Double)] = []
        let (w, h) = sizes[kind] ?? (160, 160)
        looks.append(("day", false, false, false, w, h))
        if [.large, .money, .now, .month].contains(kind) { looks.append(("night", true, false, false, w, h)) }
        if ["day", "evening", "win"].contains(state) {
            looks.append(("bare", true, true, false, w, h))
            looks.append(("mono", true, true, true, w, h))
        }
        for (look, dark, bare, mono, w, h) in looks {
            let board = WidgetBoard(w: w, h: h, dark: dark, bare: bare, mono: mono, now: shot?.frame.t ?? Date(timeIntervalSince1970: 1_798_439_040), measure: measure)
            board.draw(kind, shot)
            let page = Page(mono: mono)
            for layer in board.layers {
                switch layer {
                case let .figures(list): list.forEach(page.figure)
                case let .picture(p):
                    let clip = p.clip.map { outline in " clip-path=\"\(page.id { "<clipPath id=\"\($0)\"><path d=\"\(page.path(outline))\"/></clipPath>" })\"" } ?? ""
                    page.body += "<g\(clip)><image href=\"file://\(args[3])/\(p.name).imageset/\(p.name).png\" x=\"\(number(p.x))\" y=\"\(number(p.y))\" width=\"\(number(p.w))\" height=\"\(number(p.h))\"\(mono ? " filter=\"url(#gray)\"" : "")/></g>"
                }
            }
            board.texts.forEach { page.text($0, board.now) }
            let gray = "<filter id=\"gray\"><feColorMatrix type=\"saturate\" values=\"0\"/></filter>"
            let svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 \(w) \(h)\"><defs>\(gray)\(page.defs)</defs>\(page.body)</svg>"
            try svg.write(toFile: "\(args[4])/\(state)-\(kind.rawValue)-\(look).svg", atomically: true, encoding: .utf8)
        }
    }
}
