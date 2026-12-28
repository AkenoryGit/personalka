# Обычные виджеты: спокойные, но со своей картинкой у каждого — график месяца, календарь по дням, круг времени, лента дня.
# Днём — светлая бумага приложения, ночью — тёмное «Сияние». Размеры — dp: 4×2 = 340×160, 2×2 = 160×160, 4×4 = 340×380.
import math
from tyulya import uid
from scenes import svg, lin, rad, pill

W2, H = 340, 160
DAY = dict(name='day', bg=('#FFFDF8', '#EFEAE0'), text='#15171A', muted='#5E5C56', line=('#00897B', '#2F6FD0', '#6A3FBF'), area='#2F6FD0', track='#DDD8CC', faint='#E4DFD3', plan='#77746C',
           plus='#0B6B34', plusbg='#D3F0D8', dot='#E9502F', card='#FFFFFF', heat=('#E3DED2', '#B9DDD6', '#6FBDB2', '#2B948A', '#0B6660'), blue='#2D84E0', bluebg='#DCEBFD', bluefill='#B7D6FB')
NIGHT = dict(name='night', bg=('#0F2B3C', '#2A1E5C'), text='#F6F3EC', muted='#D3DAE8', line=('#5FF0D2', '#7CB8FF', '#B79BFF'), area='#6FD8E6', track='#FFFFFF2b', faint='#FFFFFF1c', plan='#BAC3D6',
             plus='#0C2B1A', plusbg='#8CF0B4', dot='#FF8A6E', card='#FFFFFF17', heat=('#FFFFFF1f', '#2C6E78', '#2F9C98', '#4BCBB6', '#9BF5DC'), blue='#7CB8FF', bluebg='#FFFFFF1a', bluefill='#3E6FC099')

# Декабрь 2026: заработано по дням, 1-е — вторник, сегодня понедельник 28-е.
DAYS = [6.1, 7.4, 6.9, 8.2, 3.5, 0, 6.6, 7.2, 8.0, 5.9, 8.8, 4.1, 0, 6.2, 7.9, 7.1, 8.4, 6.3, 4.6, 0, 7.7, 8.1, 6.4, 7.6, 8.5, 0, 0, 6.8]
K = 168.3 / sum(DAYS)
CUM = [round(sum(DAYS[:i + 1]) * K, 2) for i in range(28)]
FORE = [175.2, 181.0, 186.4]
PLAN = 180


def t(x, y, s, size, weight=700, fill='#000', anchor='start', extra=''):
    ls = f'letter-spacing:{-size*0.018:.2f}px;' if size >= 22 else ''
    return f'<text x="{x}" y="{y}" style="{ls}font-size:{size}px;font-weight:{weight};fill:{fill};{extra}" text-anchor="{anchor}">{s}</text>'


def base(p, w, h):
    g, d = lin([(0, p['bg'][0]), (1, p['bg'][1])], 0, 0, 1, 1)
    s = d + f'<rect width="{w}" height="{h}" fill="url(#{g})"/>'
    if p['name'] == 'night':
        a, d1 = rad([(0, '#1AA39A', .42), (1, '#1AA39A', 0)])
        b, d2 = rad([(0, '#7A4BE0', .5), (1, '#7A4BE0', 0)])
        s += d1 + d2 + f'<ellipse cx="{w*.08}" cy="0" rx="{w*.62}" ry="{h*.62}" fill="url(#{a})"/><ellipse cx="{w}" cy="{h}" rx="{w*.7}" ry="{h*.6}" fill="url(#{b})"/>'
    return s


def smooth(pts):
    """Плавная линия через точки: без петель, растёт только вверх."""
    d = f'M{pts[0][0]:.1f},{pts[0][1]:.1f}'
    for i in range(1, len(pts)):
        (x0, y0), (x1, y1) = pts[i - 1], pts[i]
        m = (x0 + x1) / 2
        d += f' C{m:.1f},{y0:.1f} {m:.1f},{y1:.1f} {x1:.1f},{y1:.1f}'
    return d


def chart(p, x0, y0, w, h, top=196, step=1, plan=None, sw=3.6):
    px = lambda i: x0 + w * i / 30
    py = lambda v: y0 + h - h * v / top
    pts = [(px(i), py(v)) for i, v in enumerate(CUM)]
    pts = [q for i, q in enumerate(pts) if i % step == 0 or i == 27]
    g, d0 = lin([(0, p['line'][0]), (.55, p['line'][1]), (1, p['line'][2])], 0, 0, 1, 0)
    a, d1 = lin([(0, p['area'], .34), (1, p['area'], .02)])
    s = d0.replace('<linearGradient ', f'<linearGradient gradientUnits="userSpaceOnUse" ', 1).replace('x1="0" y1="0" x2="1" y2="0"', f'x1="{x0}" y1="0" x2="{x0+w}" y2="0"') + d1
    s += f'<path d="{smooth(pts)} V{y0+h} H{x0} Z" fill="url(#{a})"/>'
    if plan is not None:
        s += f'<path d="M{plan},{py(PLAN):.1f} H{x0+w}" stroke="{p["plan"]}" stroke-width="1.6" stroke-dasharray="3 5" stroke-linecap="round" opacity=".9"/>'
    f = [pts[-1]] + [(px(28 + i), py(v)) for i, v in enumerate(FORE)]
    s += f'<path d="{smooth(f)}" fill="none" stroke="{p["line"][2]}" stroke-width="{sw}" stroke-dasharray=".1 {sw*1.9:.1f}" stroke-linecap="round"/>'
    s += f'<path d="{smooth(pts)}" fill="none" stroke="url(#{g})" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round"/>'
    x, y = pts[-1]
    s += f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{sw*2.7:.1f}" fill="{p["dot"]}" opacity=".25"/><circle cx="{x:.1f}" cy="{y:.1f}" r="{sw*1.45:.1f}" fill="{p["dot"]}" stroke="{p["bg"][0]}" stroke-width="2.2"/>'
    return s, px, py


def medium(p):
    s = base(p, W2, H)
    c, px, py = chart(p, 0, 58, W2 - 22, 102, plan=226)
    s += c + t(222, py(PLAN) + 4.5, 'план', 13, 600, p['muted'], 'end')
    s += t(20, 28, 'Декабрь', 14, 600, p['muted']) + t(20, 62, '168 300 ₽', 35, 800, p['text']) + t(20, 82, '94 % плана', 14.5, 700, p['text'])
    s += pill(W2 - 16, 13, '+6 900 ₽ сегодня', 13.5, p['plus'], p['plusbg'], 10, 'end', weight=700)
    s += t(W2 - 22, 149, 'к концу ≈ 186 400 ₽', 13, 600, p['text'], 'end')
    return svg(W2, H, s)


def month(p):
    s = base(p, 160, 160)
    s += t(15, 26, 'Декабрь', 13, 600, p['muted']) + t(145, 26, '94 %', 13, 700, p['text'], 'end') + t(15, 50, '168 300 ₽', 24, 800, p['text'])
    c, gap = 15.4, 3.7
    for i in range(35):
        d = i  # понедельник 30.11 — пустая клетка
        x, y = 15 + (i % 7) * (c + gap), 60 + (i // 7) * (c + gap - .6)
        if d == 0 or d > 31:
            continue
        v = DAYS[d - 1] if d <= 28 else None
        if v is None:
            s += f'<rect x="{x+.8:.1f}" y="{y+.8:.1f}" width="{c-1.6}" height="{c-1.6}" rx="4" fill="none" stroke="{p["plan"]}" stroke-width="1.3" stroke-dasharray="2.2 2.4" opacity=".75"/>'
            continue
        lvl = 0 if v == 0 else 1 if v < 5 else 2 if v < 6.8 else 3 if v < 7.8 else 4
        s += f'<rect x="{x:.1f}" y="{y:.1f}" width="{c}" height="{c}" rx="4.6" fill="{p["heat"][lvl]}"/>'
        if d == 28:
            s += f'<rect x="{x-2.2:.1f}" y="{y-2.2:.1f}" width="{c+4.4:.1f}" height="{c+4.4:.1f}" rx="6.4" fill="none" stroke="{p["dot"]}" stroke-width="2.4"/>'
    return svg(160, 160, s)


def now(p, part=.48, left='26:14'):
    s = base(p, 160, 160)
    r, m = 21, 7.5
    w = 160 - 2 * m
    # полоса времени идёт по краю виджета, от середины верха по часовой стрелке
    d = f'M80,{m} H{m+w-r} a{r},{r} 0 0 1 {r},{r} V{m+w-r} a{r},{r} 0 0 1 {-r},{r} H{m+r} a{r},{r} 0 0 1 {-r},{-r} V{m+r} a{r},{r} 0 0 1 {r},{-r} H80'
    s += f'<path d="{d}" fill="none" stroke="{p["track"]}" stroke-width="7"/><path d="{d}" pathLength="100" fill="none" stroke="{p["blue"]}" stroke-width="7" stroke-linecap="round" stroke-dasharray="{part*100:.1f} 200"/>'
    s += t(80, 40, 'осталось', 13, 600, p['muted'], 'middle') + t(80, 76, left, 38, 800, p['text'], 'middle', 'font-variant-numeric:tabular-nums;')
    s += t(80, 99, 'Никитин А.', 17, 700, p['text'], 'middle') + t(80, 117, 'ПТ · ББ', 13.5, 600, p['muted'], 'middle')
    s += t(80, 138, 'в 12:00 Морозов', 13, 600, p['text'], 'middle')
    return svg(160, 160, s)


BLUE, VIO, GRN, ORG = '#2D84E0', '#9B66E6', '#149848', '#D45E00'
SLOTS = [(7, .83, BLUE), (8, .83, BLUE), (9, .83, VIO), (11, .83, BLUE), (12, .83, BLUE), (13, .92, VIO), (15, .83, GRN), (16, .83, GRN), (17, .83, BLUE), (18, .83, BLUE), (19, .83, VIO), (20, .83, BLUE)]
NBLUE, NVIO, NGRN = '#7CB8FF', '#BE9DFF', '#6FDC93'


def large(p):
    h = 380
    n = p['name'] == 'night'
    col = {BLUE: NBLUE, VIO: NVIO, GRN: NGRN} if n else {}
    s = base(p, W2, h)
    c, px, py = chart(p, 190, 20, 130, 66, step=3, sw=3.2, plan=226)
    s += c + t(222, py(PLAN) + 4.5, 'план', 12.5, 600, p['muted'], 'end')
    s += t(20, 30, 'Декабрь', 14, 600, p['muted']) + t(20, 64, '168 300 ₽', 33, 800, p['text']) + t(20, 86, '+6 900 ₽ сегодня', 14.5, 700, '#0B6B34' if not n else '#8CF0B4')
    # лента дня 7–21: сделанные — сплошные, впереди — светлее, черта — сейчас
    y, bx = 113, lambda q: 20 + 300 * (q - 7) / 14
    s += f'<rect x="16" y="{y-5}" width="308" height="34" rx="12" fill="{p["faint"]}"/>'
    for a, dur, cc in SLOTS:
        done = a < 11
        s += f'<rect x="{bx(a):.1f}" y="{y}" width="{300*dur/14:.1f}" height="24" rx="6" fill="{col.get(cc, cc)}" opacity="{1 if a <= 11 else .42}"/>'
        if done:
            cx = bx(a) + 150 * dur / 14
            s += f'<path d="M{cx-4:.1f},{y+12} l3,3.2 l5.4,-6" fill="none" stroke="{"#0F2B3C" if n else "#fff"}" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"/>'
    nx = bx(11.4)
    s += f'<path d="M{nx:.1f},{y-8} V{y+32}" stroke="{p["dot"]}" stroke-width="3" stroke-linecap="round"/><circle cx="{nx:.1f}" cy="{y-9}" r="4.4" fill="{p["dot"]}"/>'
    s += ''.join(t(bx(q), y + 46, f'{q:02d}', 12, 600, p['muted'], 'middle' if q not in (7, 21) else ('start' if q == 7 else 'end')) for q in (7, 14, 21))
    # идущая: карточка наполняется временем
    y = 172
    cid = uid('c')
    s += f'<defs><clipPath id="{cid}"><rect x="16" y="{y}" width="308" height="70" rx="18"/></clipPath></defs><g clip-path="url(#{cid})"><rect x="16" y="{y}" width="308" height="70" fill="{p["bluebg"]}"/><rect x="16" y="{y}" width="{308*.48:.0f}" height="70" fill="{p["bluefill"]}"/><rect x="{16+308*.48-3:.0f}" y="{y}" width="3" height="70" fill="{p["blue"]}"/></g>'
    s += t(32, y + 32, 'Никитин А.', 22, 800, p['text']) + t(32, y + 54, 'ПТ · ББ · до 11:50', 14, 600, p['text'])
    s += t(308, y + 34, '26:14', 25, 800, p['text'], 'end', 'font-variant-numeric:tabular-nums;') + t(308, y + 54, 'осталось', 13, 600, p['muted'] if n else '#4C4A45', 'end')
    # дальше
    rows = [('12:00', 'Морозов Д.', 'ПТ · ББ', BLUE), ('13:00', 'Белова Е., Носова Е.', 'Сплит · ББ', VIO), ('15:00', 'Дельфины', 'Группа · ДБ', GRN)]
    y = 252
    for i, (tm, name, sub, cc) in enumerate(rows):
        yy = y + i * 34
        c1 = col.get(cc, cc)
        s += f'<rect x="16" y="{yy}" width="308" height="30" rx="10" fill="{c1}" opacity="{.17 if n else .15}"/><rect x="16" y="{yy}" width="5" height="30" rx="2.5" fill="{c1}"/>'
        s += t(30, yy + 20, tm, 14, 700, p['text'], extra='font-variant-numeric:tabular-nums;') + t(78, yy + 20, name, 15, 700, p['text']) + t(314, yy + 20, sub, 13, 600, p['muted'] if n else '#4C4A45', 'end')
    s += t(170, 370, 'ещё 5 · последняя в 20:00', 13, 600, p['muted'], 'middle')
    return svg(W2, h, s)


if __name__ == '__main__':
    print('<!doctype html><html lang="ru"><meta charset="utf-8"><style>body{margin:0;padding:24px;background:#8FA3B8;font-family:Roboto,sans-serif;display:flex;flex-wrap:wrap;gap:20px;width:1060px}svg{display:block}.wd text{font-family:Roboto,sans-serif}</style>')
    for p in (DAY, NIGHT):
        print(medium(p), month(p), now(p), '<i style="width:100%"></i>')
    print(large(DAY), large(NIGHT))
