# Картинки для приложений из рисунков макета: Тюля по настроениям, пловец, сундук. Фон прозрачный.
# Запуск: python3 art.py <папка Android res/drawable-nodpi> <папка iPhone Assets.xcassets> [путь к Chrome]
# Android — WebP 720 px, iPhone — PNG 480 px (виджет iPhone ограничен по памяти). Менять рисунок — в tyulya.py и scenes.py.
import json
import pathlib
import subprocess
import sys
import tempfile

from PIL import Image

from scenes import chest, coin, swimmer
from tyulya import seal, uid

SEAL = '-20 -20 240 240'
# имя: (рисунок, окно, наклон поднятой ласты)
ART = {
    'train': (seal('train', wave=2), SEAL),
    'swim': (seal('swim', wave=4), SEAL),
    'hello': (seal('hello', wave=2), SEAL),
    'happy': (seal('happy', wave=2), SEAL),
    'soon': (seal('soon'), SEAL),
    'rest': (seal('rest'), SEAL),
    'sleep': (seal('sleep'), SEAL),
    'win': (seal('win', wave=2), SEAL),
    'lane': (swimmer(0, 0), '-110 -74 194 114'),
}


def chests():
    """Сундук закрыт до дня выплаты; в день выплаты — открыт, в нём монеты и сияние."""
    closed = chest(0, 0) + coin(-42.4, 19.6, 7.1) + coin(38, 20.7, 6.5) + coin(-29.3, 23.9, 6.5)
    a, b, g = uid(), uid(), uid()
    heap = ''.join(coin(x, y, r) for x, y, r in ((-20, -13, 7), (20, -13, 7), (-9, -18, 7.5), (10, -19, 7.5), (0, -14, 7.5), (0, -25, 7)))
    opened = (f'<defs><linearGradient id="{a}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#8A4715"/><stop offset="1" stop-color="#4A210A"/></linearGradient>'
              f'<linearGradient id="{b}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFE27A"/><stop offset="1" stop-color="#E09400"/></linearGradient>'
              f'<linearGradient id="{g}" x1="0" y1="1" x2="0" y2="0"><stop offset="0" stop-color="#FFE27A" stop-opacity=".95"/><stop offset="1" stop-color="#FFE27A" stop-opacity="0"/></linearGradient></defs>'
              # крышка откинута назад
              f'<path d="M-31,-12 q-3,-34 31,-34 q34,0 31,34 Z" fill="url(#{a})"/><path d="M-31,-12 q-3,-34 31,-34 q34,0 31,34" fill="none" stroke="url(#{b})" stroke-width="5"/>'
              f'<path d="M-26,-12 L-40,-62 H40 L26,-12 Z" fill="url(#{g})" opacity=".75"/>')
    return closed, opened + heap + chest(0, 0, open_=True) + coin(-42.4, 19.6, 7.1) + coin(38, 20.7, 6.5) + coin(-29.3, 23.9, 6.5)


CHEST = '-56 -64 112 96'
ART['chest'], ART['chest_open'] = ((s, CHEST) for s in chests())


def draw(chrome, body, box, long_side, out):
    _, _, w, h = map(float, box.split())
    k = long_side / max(w, h)
    pw, ph = round(w * k), round(h * k)
    with tempfile.TemporaryDirectory() as tmp:
        page = pathlib.Path(tmp, 'a.html')
        page.write_text(f'<!doctype html><meta charset="utf-8"><style>html,body{{margin:0;background:transparent}}svg{{display:block}}</style>'
                        f'<svg xmlns="http://www.w3.org/2000/svg" width="{pw}" height="{ph}" viewBox="{box}">{body}</svg>', 'utf-8')
        subprocess.run([chrome, '--headless=new', '--no-sandbox', '--disable-gpu', '--hide-scrollbars', '--default-background-color=00000000',
                        f'--window-size={pw},{ph}', f'--screenshot={out}', page.as_uri()], check=True, capture_output=True)
    im = Image.open(out).convert('RGBA')
    assert im.size == (pw, ph), im.size
    return im


def main():
    android, iphone = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2])
    chrome = sys.argv[3] if len(sys.argv) > 3 else 'google-chrome'
    android.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        for name, (body, box) in ART.items():
            im = draw(chrome, body, box, 720, f'{tmp}/{name}.png')
            im.save(android / f'widget_{name}.webp', quality=88, alpha_quality=95, method=6)
            small = im.resize((im.width * 2 // 3, im.height * 2 // 3), Image.LANCZOS)
            title = 'Widget' + ''.join(p.capitalize() for p in name.split('_'))
            folder = iphone / f'{title}.imageset'
            folder.mkdir(parents=True, exist_ok=True)
            small.save(folder / f'{title}.png', optimize=True)
            (folder / 'Contents.json').write_text(json.dumps({'images': [{'filename': f'{title}.png', 'idiom': 'universal'}], 'info': {'author': 'xcode', 'version': 1}}, indent=2) + '\n')
            print(name, im.size, (android / f'widget_{name}.webp').stat().st_size, (folder / f'{title}.png').stat().st_size)


if __name__ == '__main__':
    main()
