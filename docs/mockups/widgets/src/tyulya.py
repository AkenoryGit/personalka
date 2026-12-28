# Тюля крупным планом для ярких виджетов: тот же талисман (серо-голубой тюлень в синих очках), но с объёмом и мимикой.
# Рисунок в координатах 200 × 200, ноги не нужны — снизу его закрывает вода или край виджета.
_n = [0]


def uid(p='g'):
    _n[0] += 1
    return f'{p}{_n[0]}'


BODY = 'M100,20 C60,20 37,47 35,86 C33,118 17,136 12,200 L188,200 C183,136 167,118 165,86 C163,47 140,20 100,20 Z'


def goggles(eyes='open', look=(0, 0)):
    a, b = uid(), uid()
    out = (f'<defs><linearGradient id="{a}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#B8F1FF"/><stop offset=".5" stop-color="#4FC9F7"/><stop offset="1" stop-color="#1D93DB"/></linearGradient>'
           f'<linearGradient id="{b}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#2F7BE0"/><stop offset="1" stop-color="#0E3F9A"/></linearGradient></defs>')
    # ремешок огибает голову
    out += f'<path d="M36.5,70 C56,60 144,60 163.5,70 L165,83 C146,73 54,73 35,83 Z" fill="url(#{b})"/>'
    out += '<path d="M92,72 q8,-7 16,0" stroke="#0E3F9A" stroke-width="7" fill="none" stroke-linecap="round"/>'
    for cx in (72, 128):
        out += f'<rect x="{cx-25}" y="52" width="50" height="43" rx="21" fill="url(#{a})" stroke="url(#{b})" stroke-width="6"/>'
        ex, ey = cx + look[0], 74 + look[1]
        if eyes == 'open':
            out += f'<circle cx="{ex}" cy="{ey}" r="10" fill="#0F1B28"/><circle cx="{ex-3.4}" cy="{ey-3.6}" r="3.6" fill="#fff"/><circle cx="{ex+3.4}" cy="{ey+3.4}" r="1.6" fill="#fff" opacity=".8"/>'
        elif eyes == 'happy':
            out += f'<path d="M{cx-10},{77} q10,-13 20,0" stroke="#0F1B28" stroke-width="5" fill="none" stroke-linecap="round"/>'
        elif eyes == 'sleep':
            out += f'<path d="M{cx-10},{73} q10,9 20,0" stroke="#0F1B28" stroke-width="4.5" fill="none" stroke-linecap="round"/>'
        # блик стекла
        out += f'<path d="M{cx-17},{66} q3,-8 12,-9.5" stroke="#fff" stroke-width="4" fill="none" stroke-linecap="round" opacity=".85"/>'
    return out


def closed_eyes():
    """Без очков: спит."""
    return ''.join(f'<path d="M{cx-12},74 q12,11 24,0" stroke="#22303D" stroke-width="5" fill="none" stroke-linecap="round"/>' for cx in (70, 130))


def shades():
    a = uid()
    return (f'<defs><linearGradient id="{a}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#4A4F63"/><stop offset=".55" stop-color="#1B1E2B"/><stop offset="1" stop-color="#0C0E16"/></linearGradient></defs>'
            f'<path d="M35.5,66 L164.5,66 L164.8,73 L35,73 Z" fill="#14161F"/>'
            f'<path d="M44,62 h50 q3,0 3,4 q-1,30 -26,30 q-27,0 -30,-29 q0,-5 3,-5 Z" fill="url(#{a})"/><path d="M106,62 h50 q3,0 3,5 q-3,29 -30,29 q-25,0 -26,-30 q0,-4 3,-4 Z" fill="url(#{a})"/>'
            f'<path d="M50,68 l14,0 l-14,17 Z M112,68 l14,0 l-14,17 Z" fill="#fff" opacity=".28"/>')


def muzzle(mouth='smile'):
    a = uid()
    s = (f'<defs><radialGradient id="{a}" cx=".4" cy=".25" r=".9"><stop offset="0" stop-color="#FFFFFF"/><stop offset="1" stop-color="#D3DFEA"/></radialGradient></defs>')
    if mouth == 'open':
        s += '<path d="M80,112 q20,8 40,0 q-1,25 -20,25 q-19,0 -20,-25 Z" fill="#7B2438"/><path d="M87,129 q13,-9 26,0 q-5,8 -13,8 q-8,0 -13,-8 Z" fill="#FF8A8A"/>'
    s += f'<path d="M100,96 C92,88 62,90 62,108 C62,123 84,125 100,113 C116,125 138,123 138,108 C138,90 108,88 100,96 Z" fill="url(#{a})"/>'
    if mouth == 'smile':
        s += '<path d="M78,119 q10,13 22,1 q12,12 22,-1" stroke="#22303D" stroke-width="3.6" fill="none" stroke-linecap="round" stroke-linejoin="round"/>'
    elif mouth == 'o':
        s += '<ellipse cx="100" cy="126" rx="7" ry="8.5" fill="#7B2438"/>'
    elif mouth == 'calm':
        s += '<path d="M89,120 q11,8 22,0" stroke="#22303D" stroke-width="3.4" fill="none" stroke-linecap="round"/>'
    # нос и усы
    s += '<path d="M88,92 q12,-7 24,0 q3,3 -1,8 q-6,7 -11,7 q-5,0 -11,-7 q-4,-5 -1,-8 Z" fill="#1C2733"/><ellipse cx="95" cy="93.5" rx="4.6" ry="2.4" fill="#fff" opacity=".55"/>'
    s += ''.join(f'<circle cx="{x}" cy="{y}" r="1.7" fill="#8FA5B8"/>' for x, y in ((74, 104), (80, 110), (71, 112), (126, 104), (120, 110), (129, 112)))
    s += '<path d="M64,104 q-20,-5 -34,-2 M64,111 q-18,1 -31,7 M136,104 q20,-5 34,-2 M136,111 q18,1 31,7" stroke="#EEF4F9" stroke-width="2.4" fill="none" stroke-linecap="round" opacity=".9"/>'
    return s


def cheeks():
    return '<ellipse cx="50" cy="103" rx="9" ry="6" fill="#FF8FA3" opacity=".42"/><ellipse cx="150" cy="103" rx="9" ry="6" fill="#FF8FA3" opacity=".42"/>'


def torso():
    a, b, c = uid(), uid(), uid()
    return (f'<defs><radialGradient id="{a}" cx=".32" cy=".12" r="1"><stop offset="0" stop-color="#B4C9DB"/><stop offset=".45" stop-color="#86A3BC"/><stop offset="1" stop-color="#587790"/></radialGradient>'
            f'<linearGradient id="{b}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F4F8FB"/><stop offset="1" stop-color="#C6D5E2"/></linearGradient><clipPath id="{c}"><path d="{BODY}"/></clipPath></defs>'
            f'<path d="{BODY}" fill="url(#{a})"/><g clip-path="url(#{c})"><ellipse cx="100" cy="196" rx="56" ry="58" fill="url(#{b})"/>'
            f'<path d="M52,34 q-13,14 -14,42" stroke="#fff" stroke-width="7" fill="none" stroke-linecap="round" opacity=".33"/>'
            f'<g fill="#54728B" opacity=".5"><ellipse cx="121" cy="33" rx="5" ry="3.6"/><ellipse cx="134" cy="41" rx="3.6" ry="2.8"/><ellipse cx="109" cy="29" rx="3" ry="2.2"/></g></g>')


def fin(side='r', angle=0, up=True):
    """Ласта: поднята (машет) или опущена вдоль тела."""
    a = uid()
    g = f'<defs><linearGradient id="{a}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#8DA9C1"/><stop offset="1" stop-color="#4C6A83"/></linearGradient></defs>'
    d = 'M150,150 C160,128 170,96 190,74 C200,64 209,72 206,86 C202,112 190,142 172,168 Z' if up else 'M158,132 C178,144 192,166 194,190 C195,202 182,203 176,194 C166,180 156,170 148,162 Z'
    shine = 'M196,80 C184,96 176,112 170,130' if up else 'M172,150 C182,160 187,172 189,186'
    t = f'rotate({angle} 158 150)'
    if side == 'l':
        t = f'translate(200 0) scale(-1 1) {t}'
    return f'<g transform="{t}">{g}<path d="{d}" fill="url(#{a})"/><path d="{shine}" stroke="#fff" stroke-width="4" fill="none" stroke-linecap="round" opacity=".28"/></g>'


def whistle():
    a = uid()
    return (f'<defs><linearGradient id="{a}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFE27A"/><stop offset="1" stop-color="#F2A900"/></linearGradient></defs>'
            '<path d="M50,140 Q76,172 98,176 M150,140 Q124,172 102,176" stroke="#E53935" stroke-width="6" fill="none" stroke-linecap="round"/>'
            f'<path d="M84,176 h34 v8 h-9 a13,13 0 1,1 -25,3 Z" fill="url(#{a})" stroke="#B97800" stroke-width="2.2" stroke-linejoin="round"/><circle cx="96" cy="188" r="4.6" fill="#8A5A00"/>')


def medal():
    a = uid()
    return (f'<defs><radialGradient id="{a}" cx=".35" cy=".3" r=".9"><stop offset="0" stop-color="#FFF2B0"/><stop offset=".6" stop-color="#FFC93C"/><stop offset="1" stop-color="#E09400"/></radialGradient></defs>'
            '<g transform="translate(0 -15)"><path d="M52,140 L94,176 M148,140 L106,176" stroke="#E53935" stroke-width="9" fill="none" stroke-linecap="round"/><path d="M52,140 L94,176 M148,140 L106,176" stroke="#fff" stroke-width="2.6" fill="none" stroke-linecap="round" opacity=".8"/>'
            f'<circle cx="100" cy="184" r="19" fill="url(#{a})" stroke="#C98200" stroke-width="2.6"/><path d="M100,172 l3.7,7.6 8.3,1.2 -6,5.9 1.4,8.3 -7.4,-3.9 -7.4,3.9 1.4,-8.3 -6,-5.9 8.3,-1.2 Z" fill="#fff"/></g>')


def nightcap():
    a = uid()
    return (f'<defs><linearGradient id="{a}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#8E7BFF"/><stop offset="1" stop-color="#4B32C3"/></linearGradient></defs>'
            f'<path d="M48,48 C58,4 116,-14 160,14 C178,26 188,46 184,62 C172,48 154,40 142,42 C146,46 150,50 152,54 C118,36 80,36 48,48 Z" fill="url(#{a})"/>'
            '<path d="M74,14 q10,12 8,24 M106,1 q12,16 9,33 M140,6 q6,16 0,32" stroke="#fff" stroke-width="5" fill="none" opacity=".25" stroke-linecap="round"/>'
            '<path d="M46,52 C80,36 120,36 154,54" stroke="#F3F0FF" stroke-width="13" fill="none" stroke-linecap="round"/><circle cx="186" cy="66" r="10" fill="#F3F0FF"/>')


def stopwatch(x, y, k=1):
    a = uid()
    return (f'<g transform="translate({x} {y}) scale({k})"><defs><radialGradient id="{a}" cx=".35" cy=".3" r=".9"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#D7E3EE"/></radialGradient></defs>'
            '<rect x="-5" y="-36" width="10" height="9" rx="2.5" fill="#D32F2F"/><rect x="17" y="-27" width="9" height="7" rx="2.5" fill="#D32F2F" transform="rotate(42 21 -24)"/>'
            f'<circle r="26" fill="#E53935"/><circle r="20" fill="url(#{a})"/><path d="M0,0 V-20 A20,20 0 0,1 17.3,10 Z" fill="#FFCDD2"/><path d="M0,0 V-14 M0,0 L9,5" stroke="#22303D" stroke-width="3.6" stroke-linecap="round"/><circle r="3" fill="#22303D"/></g>')


def ring_float():
    """Надувной круг вокруг тела: дальняя половина — за телом, ближняя — перед ним."""
    a = uid()
    seg = lambda y, clip: (f'<g clip-path="url(#{clip})"><ellipse cx="100" cy="{y}" rx="92" ry="33" fill="none" stroke="#fff" stroke-width="30"/>'
                           f'<ellipse cx="100" cy="{y}" rx="92" ry="33" fill="none" stroke="#F4511E" stroke-width="30" stroke-dasharray="46 46"/><ellipse cx="100" cy="{y-8}" rx="90" ry="30" fill="none" stroke="#fff" stroke-width="5" opacity=".45"/></g>')
    c1, c2 = uid('c'), uid('c')
    clips = f'<defs><clipPath id="{c1}"><rect x="-20" y="90" width="240" height="66"/></clipPath><clipPath id="{c2}"><rect x="-20" y="156" width="240" height="80"/></clipPath></defs>'
    return clips + seg(156, c1), seg(156, c2)


def seal(mood='train', x=0, y=0, k=1.0, wave=0, clip=None):
    """Тюля целиком. mood: train, swim (как train, но без свистка — он под водой), soon, rest, sleep, win, hello, look."""
    back, front = '', ''
    if mood == 'train':
        s = fin('l', 0, False) + torso() + cheeks() + goggles('open', (2, -1)) + muzzle('open') + whistle() + fin('r', wave, True)
    elif mood == 'swim':
        s = fin('l', 0, False) + torso() + cheeks() + goggles('open', (2, -1)) + muzzle('open') + fin('r', wave, True)
    elif mood == 'hello':
        s = fin('l', 0, False) + torso() + cheeks() + goggles('open') + muzzle('smile') + fin('r', wave, True)
    elif mood == 'happy':
        s = fin('l', 0, True) + fin('r', wave, True) + torso() + cheeks() + goggles('happy') + muzzle('open')
    elif mood == 'soon':
        s = fin('l', 0, False) + torso() + cheeks() + goggles('open', (5, 3)) + muzzle('o') + stopwatch(170, 138, 1.05) + fin('r', 8, False)
    elif mood == 'rest':
        back, front = ring_float()
        s = back + torso() + cheeks() + shades() + muzzle('smile') + front + fin('l', 38, False) + fin('r', 38, False)
    elif mood == 'sleep':
        s = fin('l', 0, False) + fin('r', 0, False) + torso() + cheeks() + closed_eyes() + muzzle('calm') + nightcap()
    elif mood == 'win':
        s = fin('l', 6, True) + fin('r', wave, True) + torso() + cheeks() + goggles('happy') + muzzle('open') + medal()
    else:
        s = torso() + goggles() + muzzle()
    return f'<g transform="translate({x} {y}) scale({k})">{s}</g>'


if __name__ == '__main__':
    out = ['<svg xmlns="http://www.w3.org/2000/svg" width="1300" height="520" viewBox="0 0 1300 520"><rect width="1300" height="520" fill="#5BB8F0"/>']
    for i, m in enumerate(['train', 'hello', 'happy', 'soon', 'rest', 'sleep', 'win']):
        out.append(f'<svg x="{20 + (i % 5) * 250}" y="{20 + (i // 5) * 250}" width="230" height="230" viewBox="-20 -20 240 240">{seal(m)}</svg>')
    print('<!doctype html><meta charset="utf-8"><style>body{margin:0}</style>' + ''.join(out) + '</svg>')
