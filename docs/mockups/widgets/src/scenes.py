# Яркие виджеты: каждая — целая сцена на весь виджет, рисуется кодом под его размер. Размеры — dp, 4×2 = 340×160, 2×2 = 160×160.
import math
from tyulya import seal, uid

W2, H = 340, 160


def svg(w, h, body, r=28):
    c = uid('r')
    return f'<svg class="wd" width="{w}" height="{h}" viewBox="0 0 {w} {h}"><defs><clipPath id="{c}"><rect width="{w}" height="{h}" rx="{r}"/></clipPath></defs><g clip-path="url(#{c})">{body}</g></svg>'


def lin(stops, x1=0, y1=0, x2=0, y2=1):
    i = uid()
    s = ''.join(f'<stop offset="{o}" stop-color="{c}"' + (f' stop-opacity="{a}"' if a is not None else '') + '/>' for o, c, a in [(*q, None) if len(q) == 2 else q for q in stops])
    return i, f'<defs><linearGradient id="{i}" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}">{s}</linearGradient></defs>'


def rad(stops, cx=.5, cy=.5, r=.5):
    i = uid()
    s = ''.join(f'<stop offset="{o}" stop-color="{c}" stop-opacity="{a}"/>' for o, c, a in stops)
    return i, f'<defs><radialGradient id="{i}" cx="{cx}" cy="{cy}" r="{r}">{s}</radialGradient></defs>'


def t(x, y, s, size, weight=700, fill='#fff', anchor='start', op=1, extra=''):
    ls = f'letter-spacing:{-size*0.018:.2f}px;' if size >= 22 else ''
    return f'<text x="{x}" y="{y}" style="{ls}font-size:{size}px;font-weight:{weight};fill:{fill};opacity:{op};{extra}" text-anchor="{anchor}">{s}</text>'


def pill(x, y, s, size=13, fg='#fff', bg='#ffffff2e', pad=10, anchor='start', w=None, weight=600):
    w = w or (len(s) * size * .54 + pad * 2)
    h = size + 11
    x0 = x if anchor == 'start' else x - w
    return f'<rect x="{x0:.1f}" y="{y}" width="{w:.1f}" height="{h}" rx="{h/2}" fill="{bg}"/>' + t(x0 + w / 2, y + h / 2 + size * .355, s, size, weight, fg, 'middle')


def wave(w, h, y, amp, length, phase=0):
    n = int(w / length) + 4
    x = -length * 2 + phase
    d = f'M{x},{y}'
    for i in range(n * 2):
        d += f' q{length/4},{-amp if i % 2 == 0 else amp} {length/2},0'
    return d + f' V{h} H{x} Z'


def bubbles(pts, op=.5):
    return ''.join(f'<circle cx="{x}" cy="{y}" r="{r}" fill="#fff" fill-opacity=".14" stroke="#fff" stroke-opacity="{op}" stroke-width="1.2"/><circle cx="{x-r*.35:.1f}" cy="{y-r*.35:.1f}" r="{r*.22:.1f}" fill="#fff" opacity=".9"/>' for x, y, r in pts)


# --- Бассейн плана ---
def pool(pct=94, label='Декабрь', big='168 300 ₽', sub='94 % плана', mood='swim', note=None):
    top = 38
    y = top + (H - top) * (1 - pct / 100)
    wall, d0 = lin([(0, '#0E4A9C'), (1, '#072A5E')])
    back, d1 = lin([(0, '#63C5FF'), (1, '#1565C0')])
    front = uid()
    d2 = (f'<defs><linearGradient id="{front}" gradientUnits="userSpaceOnUse" x1="0" y1="{y+3:.0f}" x2="0" y2="{max(y+60, H):.0f}"><stop offset="0" stop-color="#2A8FE6" stop-opacity=".62"/>'
          f'<stop offset="{34/(max(y+60, H)-y-3):.2f}" stop-color="#1A73CF" stop-opacity=".93"/><stop offset="{50/(max(y+60, H)-y-3):.2f}" stop-color="#1565C0"/><stop offset="1" stop-color="#0A3C8F"/></linearGradient></defs>')
    crest = uid()
    d2 += f'<defs><linearGradient id="{crest}" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="{W2}" y2="0"><stop offset=".5" stop-color="#D6F1FF" stop-opacity="0"/><stop offset=".68" stop-color="#D6F1FF" stop-opacity=".95"/></linearGradient></defs>'
    tiles = ''.join(f'<path d="M{x},0 V{H}" stroke="#fff" stroke-width="1" opacity=".07"/>' for x in range(20, W2, 20)) + ''.join(f'<path d="M0,{yy} H{W2}" stroke="#fff" stroke-width="1" opacity=".07"/>' for yy in range(14, H, 20))
    s = d0 + d1 + d2 + f'<rect width="{W2}" height="{H}" fill="url(#{wall})"/>' + tiles
    # отметка плана — бортик с дорожкой поплавков
    s += f'<path d="M0,{top} H{W2}" stroke="#fff" stroke-width="2" stroke-dasharray="7 6" opacity=".75"/>'
    s += f'<path d="{wave(W2, H, y, 7, 86, 20)}" fill="url(#{back})" opacity=".85"/>'
    k = .6 if pct > 80 else .68
    s += seal(mood, 316 - 100 * k * 1.06 - (42 if pct > 80 else 53), y - (92 if pct > 80 else 103) * k, k, wave=4)
    # у поверхности вода прозрачнее, глубже тела не видно
    s += f'<path d="{wave(W2, H, y + 9, 6, 96, -14)}" fill="url(#{front})"/>'
    s += f'<path d="{wave(W2, H, y + 9, 6, 96, -14).split(" V")[0]}" fill="none" stroke="url(#{crest})" stroke-width="2.4"/>'
    # лучи и пузыри
    ray, d3 = lin([(0, '#fff', 0), (.2, '#fff', .2), (1, '#fff', 0)])
    s += d3 + ''.join(f'<path d="M{x},{y+14} l{w},0 l{w+26},{H} l{-w-52},0 Z" fill="url(#{ray})" opacity=".55"/>' for x, w in ((150, 16), (196, 26), (300, 18)))
    s += bubbles([(222, 128, 4), (236, 112, 2.6), (318, 120, 5), (306, 138, 3), (206, 146, 3)])
    shade, d4 = lin([(0, '#062A63', .5), (.55, '#062A63', .36), (1, '#062A63', 0)], 0, 0, 1, 0)
    s += d4 + f'<rect y="{top+2}" width="232" height="{H}" fill="url(#{shade})"/>'
    s += pill(20, top - 11, 'план', 12, '#0A3C8F', '#FFD54A', 9, weight=700)
    s += t(20, 78, label, 14, 500, op=.95) + t(20, 113, big, 36, 800) + t(20, 138, sub, 17, 700)
    return svg(W2, H, s)


# --- Дорожка ---
def rope(y, h=9, phase=0, colors=('#FFFFFF', '#FFFFFF', '#FF5252', '#FF5252')):
    s = f'<path d="M0,{y+h/2} H{W2}" stroke="#00332E" stroke-width="{h}" opacity=".25" transform="translate(0 4)"/>'
    x, i = -phase, 0
    while x < W2:
        s += f'<rect x="{x}" y="{y}" width="11" height="{h}" rx="3.4" fill="{colors[i % len(colors)]}"/><rect x="{x+1.5}" y="{y+1.2}" width="8" height="2.4" rx="1.2" fill="#fff" opacity=".6"/>'
        x += 12.6
        i += 1
    return s


def swimmer(x, y, k=1.0):
    """Тюля плывёт кролем: сбоку, голова крупно, рука — в гребке."""
    a, b, c = uid(), uid(), uid()
    g = (f'<defs><radialGradient id="{a}" cx=".45" cy=".1" r="1"><stop offset="0" stop-color="#BDD1E1"/><stop offset=".5" stop-color="#86A3BC"/><stop offset="1" stop-color="#587790"/></radialGradient>'
         f'<linearGradient id="{b}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#C6F3FF"/><stop offset=".55" stop-color="#4FC9F7"/><stop offset="1" stop-color="#1D93DB"/></linearGradient>'
         f'<linearGradient id="{c}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#8DA9C1"/><stop offset="1" stop-color="#4C6A83"/></linearGradient></defs>')
    # хвост, тело, живот
    g += f'<path d="M-70,2 C-84,-14 -98,-16 -104,-12 C-100,-2 -96,4 -92,8 C-98,14 -100,22 -98,28 C-88,28 -76,18 -68,10 Z" fill="url(#{c})"/>'
    g += f'<path d="M-76,6 C-56,-20 -20,-30 20,-28 L34,28 C-10,32 -54,26 -76,6 Z" fill="url(#{a})"/><path d="M-46,18 C-16,28 14,28 34,22 L28,30 C-4,33 -30,29 -46,18 Z" fill="#EAF1F7"/>'
    # рука в гребке — поднята над водой
    g += f'<path d="M-14,-14 C-16,-40 -2,-60 18,-66 C28,-68 32,-60 26,-52 C14,-40 12,-26 14,-10 Z" fill="url(#{c})"/><path d="M-3,-26 C-1,-42 8,-52 18,-57" stroke="#fff" stroke-width="3.4" fill="none" stroke-linecap="round" opacity=".35"/>'
    # голова
    g += f'<circle cx="38" cy="-6" r="35" fill="url(#{a})"/><path d="M14,-26 q9,-11 24,-11" stroke="#fff" stroke-width="5" fill="none" stroke-linecap="round" opacity=".4"/>'
    g += '<path d="M3.5,-12 C20,-19 50,-21 71,-17 L72.5,-6 C52,-10 22,-8 3,0 Z" fill="#1557B8"/>'
    g += f'<rect x="30" y="-28" width="38" height="31" rx="15" fill="url(#{b})" stroke="#0E3F9A" stroke-width="5"/><circle cx="52" cy="-12" r="7.6" fill="#0F1B28"/><circle cx="49.2" cy="-15" r="2.8" fill="#fff"/><circle cx="54.8" cy="-9.4" r="1.2" fill="#fff" opacity=".8"/><path d="M36,-18 q2,-5 8,-6" stroke="#fff" stroke-width="3" fill="none" stroke-linecap="round" opacity=".85"/>'
    g += '<path d="M50,20 q12,6 24,-2 q-2,14 -13,14 q-9,0 -11,-12 Z" fill="#7B2438"/><path d="M47,8 q13,-9 27,-2 q8,7 0,13 q-14,8 -26,1 q-6,-6 -1,-12 Z" fill="#F4F8FB"/><path d="M66,0 q10,-3 13,3 q0,7 -7,8 q-8,-2 -6,-11 Z" fill="#1C2733"/><ellipse cx="71.5" cy="2.6" rx="2.6" ry="1.4" fill="#fff" opacity=".6"/>'
    g += '<ellipse cx="31" cy="11" rx="7" ry="4.6" fill="#FF8FA3" opacity=".5"/><circle cx="55" cy="12" r="1.4" fill="#8FA5B8"/><circle cx="60" cy="15" r="1.4" fill="#8FA5B8"/>'
    return f'<g transform="translate({x} {y}) scale({k})">{g}</g>'


def lane(p=.44, label='СЕЙЧАС', name='Никитин А.', sub='ПТ · ББ', right='до 11:50'):
    deck, d0 = lin([(0, '#00796B'), (1, '#004D43')])
    water, d1 = lin([(0, '#2AD1C0'), (1, '#00897B')])
    s = d0 + d1 + f'<rect width="{W2}" height="{H}" fill="url(#{deck})"/>'
    y0 = 84
    s += f'<rect y="{y0}" width="{W2}" height="{H-y0}" fill="url(#{water})"/>'
    net = ''.join(f'<path d="M{x},{y} q14,-9 28,0 q14,9 28,0" />' for y in range(y0 + 16, H, 14) for x in range(-20 + (y * 7) % 31, W2, 56))
    s += f'<g fill="none" stroke="#fff" stroke-width="2.4" opacity=".2" stroke-linecap="round">{net}</g>'
    # финиш — жёлтый щит с крестом
    s += f'<rect x="{W2-15}" y="{y0+6}" width="15" height="{H-y0-6}" fill="#FFC93C"/><path d="M{W2-15},{(y0+H)/2+1} h15 M{W2-7},{y0+6} V{H}" stroke="#7A5200" stroke-width="3.4"/>'
    x = 104 + (W2 - 196) * p
    s += rope(y0 - 3)
    # след
    s += ''.join(f'<path d="M{x-w0:.0f},{yy} h{-w1}" stroke="#fff" stroke-width="{sw}" stroke-linecap="round" opacity="{o}"/>' for w0, w1, yy, sw, o in ((92, 30, 111, 4, .7), (100, 46, 122, 5, .9), (90, 24, 134, 4, .65), (136, 22, 113, 3, .4), (160, 26, 128, 3, .4)))
    s += swimmer(x, 116, .84)
    foam = f'M{x-86:.0f},130 q14,-9 28,0 t28,0 t28,0 t28,0 t28,0 t26,0'
    s += f'<path d="{foam} V{H+10} H{x-86:.0f} Z" fill="#12A594" opacity=".62"/><path d="{foam}" stroke="#fff" stroke-width="4.6" fill="none" stroke-linecap="round" opacity=".95"/>'
    s += ''.join(f'<circle cx="{x+dx:.0f}" cy="{116+dy}" r="{r}" fill="#fff" opacity=".95"/>' for dx, dy, r in ((78, -10, 3.4), (86, 0, 2.6), (80, 8, 3), (32, -54, 2.6), (24, -62, 1.8), (-94, -6, 3), (-102, 4, 4), (-92, 12, 3.4)))
    s += rope(H - 9, 9, 6)
    s += t(20, 28, label, 12, 700, '#B2F5EA', extra='letter-spacing:.7px;') + pill(W2 - 16, 13, right, 15, '#004D43', '#FFFFFF', 12, 'end', weight=700)
    s += t(20, 58, name, 28, 800) + t(W2 - 18, 60, sub, 14, 600, anchor='end', op=.95)
    return svg(W2, H, s)


# --- Тюля: пять настроений ---
def sun_rays(cx, cy, color, op, n=16, r=330):
    s = ''
    for i in range(n):
        a = 2 * math.pi * i / n
        b = a + math.pi / n
        s += f'<path d="M{cx},{cy} L{cx+r*math.cos(a):.0f},{cy+r*math.sin(a):.0f} L{cx+r*math.cos(b):.0f},{cy+r*math.sin(b):.0f} Z"/>'
    return f'<g fill="{color}" opacity="{op}">{s}</g>'


def confetti():
    """Конфетти сыплется вокруг Тюли и по верху — на буквы и подписи не попадает."""
    import random
    r = random.Random(11)
    cs = ['#FF5252', '#FFD54A', '#40C4FF', '#FFFFFF', '#B388FF']
    out, n = '', 0
    while n < 40:
        x, y = r.randint(4, W2 - 8), r.randint(2, H - 6)
        if x < 206 and y > 16:
            continue
        w, h, a = r.choice((5, 6, 8)), r.choice((9, 4, 6)), r.randint(0, 90)
        out += f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="1.6" fill="{r.choice(cs)}" transform="rotate({a} {x+w/2} {y+h/2})" opacity=".95"/>'
        n += 1
    return out


MOODS = {
    'train': (('#FFD84F', '#FFA726'), '#3A2600', 'Плывём!', 'Никитин А. · до 11:50', 'ещё 8 сегодня', '#ffffff66'),
    'soon': (('#7FE3FF', '#29A9EE'), '#062B45', 'Скоро!', 'Морозов Д. в 12:00', 'через 10 мин', '#ffffff73'),
    'rest': (('#FFB199', '#FF7E8A'), '#4A0D1E', 'Окно', 'до 15:00 · Дельфины', 'ещё 5 сегодня', '#ffffff66'),
    'sleep': (('#4A3BB0', '#17123F'), '#FFFFFF', 'Отдыхаем', 'завтра первая в 07:00', 'завтра 11', '#ffffff2b'),
    'win': (('#5BE08A', '#17A25B'), '#03311A', 'План есть!', 'декабрь: 101 %', 'можно выдохнуть', '#ffffff66'),
}


def tyulya(mood='train'):
    (c0, c1), fg, big, line, chip, bg = MOODS[mood]
    g, d0 = lin([(0, c0), (1, c1)], 0, 0, 1, 1)
    s = d0 + f'<rect width="{W2}" height="{H}" fill="url(#{g})"/>'
    cx = 248
    if mood in ('train', 'win'):
        s += sun_rays(cx, 92, '#fff', .2)
    if mood == 'soon':
        s += ''.join(f'<circle cx="{cx}" cy="96" r="{r}" fill="#fff" opacity=".13"/>' for r in (60, 92, 126))
    if mood == 'rest':
        s += f'<circle cx="{cx+58}" cy="26" r="17" fill="#FFF3C4"/><circle cx="{cx+58}" cy="26" r="26" fill="#FFF3C4" opacity=".3"/>'
    if mood == 'sleep':
        s += ''.join(f'<circle cx="{x}" cy="{y}" r="{r}" fill="#fff" opacity="{o}"/>' for x, y, r, o in ((178, 22, 1.6, .9), (172, 100, 1.1, .7), (150, 14, 1.2, .6), (326, 70, 1.5, .8), (120, 34, 1, .6), (244, 14, 1.3, .8), (186, 88, 1.2, .5)))
        s += f'<path d="M322,14 a17,17 0 1,0 11,29 a14,14 0 0,1 -11,-29 Z" fill="#FFE9A8"/>'
        s += t(190, 62, 'z', 15, 700, '#D9D2FF') + t(199, 45, 'z', 20, 700, '#D9D2FF') + t(213, 27, 'z', 26, 700, '#D9D2FF')
    if mood == 'win':
        s += confetti()
    x, y0, k = {'train': (161, 12, .84), 'soon': (164, 12, .84), 'rest': (159, 8, .84), 'sleep': (172, 22, .84), 'win': (166, 14, .8)}[mood]
    s += seal(mood, x, y0, k, wave=2)
    if mood in ('train', 'soon', 'rest'):
        w0, d1 = lin([(0, '#38B6FF'), (1, '#1284DB')])
        s += d1 + f'<path d="{wave(W2, H, 142, 6, 74, 8)}" fill="#8EDBFF"/><path d="{wave(W2, H, 149, 5, 88, -20)}" fill="url(#{w0})"/>'
    y = 0 if mood in ('train', 'soon', 'rest') else 8
    fs = 34 if len(big) < 8 else 31
    s += t(20, 50 + y, big, fs, 800, fg) + t(20, 75 + y, line, 15, 600, fg) + pill(20, 90 + y, chip, 13.5, fg, bg, 12)
    return svg(W2, H, s)


# --- Ступень бонуса ---
def steps(tier=2, part=.62, left='14 ПТ', sub='до ступени 3'):
    g, d0 = lin([(0, '#7C4DFF'), (1, '#3A1A9E')], 0, 0, .6, 1)
    s = d0 + f'<rect width="160" height="160" fill="url(#{g})"/>' + ''.join(f'<circle cx="138" cy="66" r="{r}" fill="#fff" opacity=".07"/>' for r in (26, 46, 70))
    f1, d1 = lin([(0, '#7C5CF0'), (1, '#4E2BC4')])
    f2, d2 = lin([(0, '#DCD0FF'), (1, '#A48AF7')])
    f3, d3 = lin([(0, '#FFE27A'), (1, '#F2A900')])
    s += d1 + d2 + d3
    for i, (x, h, f, c) in enumerate(((0, 24, f1, '#fff'), (54, 40, f2, '#2A0F80'), (108, 62, f3, '#5A3600'))):
        s += f'<rect x="{x}" y="{160-h}" width="52" height="{h+4}" rx="7" fill="url(#{f})"/><rect x="{x}" y="{160-h}" width="52" height="6" rx="3" fill="#fff" opacity=".45"/>'
        s += t(x + 26, 160 - h + 24 if h > 30 else 156, str(tier - 1 + i) if tier + i > 1 else '', 18 if h > 30 else 15, 800, c, 'middle', .95)
    # путь прыжка: точки — сколько уже набрано
    n = 8
    for i in range(n):
        a = i / (n - 1)
        x = 86 + 46 * a
        y = 78 - 26 * math.sin(math.pi * (.18 + .62 * a)) + 6 * a
        s += f'<circle cx="{x:.1f}" cy="{y:.1f}" r="2.6" fill="{"#FFE27A" if a <= part else "#fff"}" opacity="{1 if a <= part else .4}"/>'
    s += f'<path d="M134,70 l4.4,9 9.9,1.4 -7.2,7 1.7,9.8 -8.8,-4.6 -8.8,4.6 1.7,-9.8 -7.2,-7 9.9,-1.4 Z" fill="#FFF3C4" stroke="#F2A900" stroke-width="1.4"/>'
    s += seal('hello', 47, 76, .33, wave=0)
    # подставка поверх низа рисунка
    s += f'<rect x="54" y="120" width="52" height="44" rx="7" fill="url(#{f2})"/><rect x="54" y="120" width="52" height="6" rx="3" fill="#fff" opacity=".45"/>' + t(80, 146, str(tier), 18, 800, '#2A0F80', 'middle')
    s += t(16, 34, 'ещё ' + left, 22, 800) + t(16, 52, sub, 13, 600, '#E9E2FF')
    return svg(160, 160, s)


# --- День ---
def day(hour=11.4, amount='+6 900 ₽', line='3 из 12', starts=(7, 8, 9, 11, 12, 13, 15, 16, 17, 18, 19, 20), over=False):
    def look(h):
        if h < 8: return ('#FF9A76', '#FFD3A1', '#3D1410')
        if h < 17: return ('#2E9BFF', '#9FE0FF', '#04233F')
        if h < 20.5: return ('#5B2A86', '#FF8A5B', '#FFFFFF')
        return ('#0B1238', '#2E2A6B', '#FFFFFF')
    c0, c1, fg = look(hour)
    g, d0 = lin([(0, c0), (1, c1)])
    s = d0 + f'<rect width="160" height="160" fill="url(#{g})"/>'
    night = hour >= 20.5
    if night:
        s += ''.join(f'<circle cx="{x}" cy="{y}" r="{r}" fill="#fff" opacity="{o}"/>' for x, y, r, o in ((24, 74, 1.2, .8), (60, 62, 1, .6), (100, 58, 1.4, .8), (140, 74, 1, .7), (120, 92, 1.1, .5), (44, 98, 1, .5), (82, 80, .9, .6)))
    lo, hi = 7, 21
    px = lambda h: 16 + 128 * (h - lo) / (hi - lo)
    py = lambda h: 128 - 52 * math.sin(math.pi * min(1, max(0, (h - lo) / (hi - lo))))
    arc = 'M' + ' L'.join(f'{px(lo+(hi-lo)*i/40):.1f},{py(lo+(hi-lo)*i/40):.1f}' for i in range(41))
    s += f'<path d="{arc}" fill="none" stroke="#fff" stroke-width="2" stroke-dasharray="2 5" stroke-linecap="round" opacity=".75"/>'
    for h in starts:
        done = h + .8 <= hour
        s += f'<circle cx="{px(h+.4):.1f}" cy="{py(h+.4):.1f}" r="4.6" fill="{"#FFD54A" if done else "#ffffff"}" fill-opacity="{1 if done else .45}" stroke="#fff" stroke-width="1.4"/>'
    if not night:
        x, y = px(hour), py(hour)
        s += f'<circle cx="{x:.1f}" cy="{y:.1f}" r="21" fill="#FFE27A" opacity=".28"/><circle cx="{x:.1f}" cy="{y:.1f}" r="15" fill="#FFE27A" opacity=".45"/><circle cx="{x:.1f}" cy="{y:.1f}" r="10.5" fill="#FFC93C"/><circle cx="{x-3:.1f}" cy="{y-3:.1f}" r="4" fill="#fff" opacity=".7"/>'
    else:
        s += f'<circle cx="80" cy="104" r="17" fill="#FFE9A8" opacity=".16"/><path d="M78,93 a12,12 0 1,0 10,19 a10.5,10.5 0 0,1 -10,-19 Z" fill="#FFE9A8"/>'
    w0, d1 = lin([(0, '#1E88E5' if not night else '#26348F'), (1, '#0A3C8F' if not night else '#0B1238')])
    s += d1 + f'<path d="{wave(160, 160, 128, 4, 52, 0)}" fill="url(#{w0})"/>'
    if not night:
        s += ''.join(f'<path d="M{px(hour)-w/2:.1f},{yy} h{w}" stroke="#FFE27A" stroke-width="2.6" stroke-linecap="round" opacity=".75"/>' for w, yy in (((26, 136), (16, 143)) if px(hour) > 92 else ((26, 134),)))
    s += t(16, 152, line, 13, 700)
    s += t(16, 28, 'Сегодня', 13, 600, fg) + t(16, 55, amount, 26, 800, fg)
    return svg(160, 160, s)


# --- До получки ---
def chest(x, y, k=1, open_=False):
    a, b = uid(), uid()
    s = (f'<defs><linearGradient id="{a}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#B5651D"/><stop offset="1" stop-color="#6E3410"/></linearGradient><linearGradient id="{b}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFE27A"/><stop offset="1" stop-color="#E09400"/></linearGradient></defs>')
    if not open_:
        s += f'<path d="M-32,-8 q0,-24 32,-24 q32,0 32,24 Z" fill="url(#{a})"/><path d="M-32,-8 q0,-24 32,-24 q32,0 32,24" fill="none" stroke="url(#{b})" stroke-width="5"/>'
    s += f'<rect x="-32" y="-10" width="64" height="34" rx="5" fill="url(#{a})"/><rect x="-32" y="-12" width="64" height="6" rx="2" fill="url(#{b})"/><path d="M-22,-8 V24 M22,-8 V24" stroke="url(#{b})" stroke-width="5"/><rect x="-7" y="-14" width="14" height="16" rx="3.5" fill="url(#{b})"/><circle cy="-7" r="2.4" fill="#5A2D0C"/><path d="M0,-6 v5" stroke="#5A2D0C" stroke-width="2.2" stroke-linecap="round"/>'
    return f'<g transform="translate({x} {y}) scale({k})">{s}</g>'


def coin(x, y, r=7):
    return f'<circle cx="{x}" cy="{y}" r="{r}" fill="#FFC93C" stroke="#E09400" stroke-width="1.6"/><circle cx="{x-r*.3}" cy="{y-r*.3}" r="{r*.28}" fill="#fff" opacity=".85"/>'


def payday(days='13', unit='дней', line='10.01 · ≈ 103 980 ₽', part=.55):
    g, d0 = lin([(0, '#C91A5E'), (.45, '#A00E47'), (1, '#4A0530')])
    s = d0 + f'<rect width="160" height="160" fill="url(#{g})"/>'
    ray, d1 = lin([(0, '#fff', .26), (1, '#fff', 0)])
    s += d1 + f'<path d="M96,0 h26 l30,130 h-86 Z" fill="url(#{ray})"/><path d="M20,0 h14 l10,110 h-44 Z" fill="url(#{ray})" opacity=".6"/>'
    glow, d2 = rad([(0, '#FFE27A', .9), (.5, '#FFB300', .35), (1, '#FFB300', 0)])
    s += d2 + f'<circle cx="114" cy="100" r="58" fill="url(#{glow})"/>'
    s += chest(115, 104, .92) + coin(76, 122, 6.5) + coin(150, 123, 6) + coin(88, 126, 6)
    s += '<path d="M0,131 q30,-9 62,-4 t98,-3 V160 H0 Z" fill="#5C0A35"/>'
    s += bubbles([(144, 56, 3.4), (150, 42, 2.2), (136, 38, 2.6)], .6)
    s += t(16, 28, 'До получки', 13, 600, '#FFFFFF') + t(14, 82, days, 56, 800) + t(16, 103, unit, 17, 700)
    s += t(16, 149, line, 13, 700)
    return svg(160, 160, s)


if __name__ == '__main__':
    print('<!doctype html><html lang="ru"><meta charset="utf-8"><style>body{margin:0;padding:24px;background:#C9CED6;font-family:Roboto,sans-serif;display:flex;flex-wrap:wrap;gap:20px;width:1100px}svg{display:block}.wd text{font-family:Roboto,sans-serif}</style>')
    print(pool(), pool(38, sub='38 % плана', big='68 200 ₽', mood='hello'), lane(), *[tyulya(m) for m in MOODS], steps(), day(), day(18.5, '+11 500 ₽', '10 из 12'), day(21.5, '+13 800 ₽', '12 из 12'), payday())
