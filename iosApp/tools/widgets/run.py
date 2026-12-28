"""Виджеты iPhone картинками без Mac (шаг 5.58).

Нужны: swiftc (Linux или Mac), Chrome, fontTools и шрифт, похожий на шрифт iPhone, — Inter (rsms.me/inter).
Сначала кадры: ./gradlew :shared:ui:jvmTest --tests '*WidgetFramesTest*' — лягут в shared/ui/build/widget-frames.
Запуск: python3 run.py <InterVariable.ttf> <куда> [chrome] [swiftc] — в папке появятся SVG и листы PNG по виджетам.
Как рисует сам iPhone, проверяет `ios.yml`; здесь — места, размеры и переносы.
"""
import json
import pathlib
import subprocess
import sys

from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

ROOT = pathlib.Path(__file__).resolve().parents[3]
WIDGETS = ROOT / 'iosApp' / 'PersonalkaWidgets'
KINDS = ['large', 'money', 'now', 'month', 'pool', 'lane', 'tyulya', 'bonus', 'day', 'payday']
LETTERS = [chr(c) for c in [*range(32, 127), *range(0x410, 0x450), 0x401, 0x451, 0xA0, 0x20BD, 0x2022, 0x2026, 0x2248, 0x2212, 0xB7, 0x2013, 0x2014, 0xAB, 0xBB, 0x2116]]


def widths(font):
    out = {}
    for weight in (500, 600, 700, 800):
        f = instantiateVariableFont(TTFont(font), {'wght': weight, 'opsz': 24})
        cmap, hmtx, em = f.getBestCmap(), f['hmtx'], f['head'].unitsPerEm
        out[weight] = {c: hmtx[cmap[ord(c)]][0] / em for c in LETTERS if ord(c) in cmap}
    return out


def main():
    font, out = pathlib.Path(sys.argv[1]).resolve(), pathlib.Path(sys.argv[2]).resolve()
    chrome = sys.argv[3] if len(sys.argv) > 3 else 'google-chrome'
    swiftc = sys.argv[4] if len(sys.argv) > 4 else 'swiftc'
    out.mkdir(parents=True, exist_ok=True)
    table = out / 'widths.json'
    if not table.exists():
        table.write_text(json.dumps(widths(font)), 'utf-8')
    pure = [WIDGETS / f'{n}.swift' for n in ('Model', 'Sample', 'WidgetBoard', 'PlainWidgets', 'BrightWidgets')]
    subprocess.run([swiftc, '-swift-version', '5', *pure, pathlib.Path(__file__).with_name('main.swift'), '-o', out / 'widgets'], check=True)
    for old in out.glob('*.svg'):
        old.unlink()
    subprocess.run([out / 'widgets', ROOT / 'shared' / 'ui' / 'build' / 'widget-frames', table, WIDGETS / 'Assets.xcassets', out], check=True)
    style = (f'@font-face{{font-family:Inter;src:url(file://{font});font-weight:100 900}}'
             'body{margin:12px;background:#8a8f98;font:12px Inter;color:#fff;width:1480px}figure{display:inline-block;margin:6px}'
             'svg{display:block;border-radius:22px;font-family:Inter}.clock{font-variant-numeric:tabular-nums}.bare svg,.mono svg{background:#111}figcaption{padding:3px 6px}')
    for kind in KINDS:
        page = [f'<!doctype html><meta charset="utf-8"><style>{style}</style>']
        for svg in sorted(out.glob(f'*-{kind}-*.svg')):
            state, _, look = svg.stem.rsplit('-', 2)
            text = svg.read_text('utf-8')
            # Имена переливов у каждой картинки свои: на листе их много.
            mark = f'{state}{look}'
            text = text.replace('id="i', f'id="{mark}i').replace('url(#i', f'url(#{mark}i').replace('"gray"', f'"{mark}gray"').replace('#gray', f'#{mark}gray')
            wide = 340 if 'viewBox="0 0 340' in text else 160
            page.append(f'<figure class="{look}">{text.replace("<svg ", f"<svg width={wide} ", 1)}<figcaption>{state} · {look}</figcaption></figure>')
        html = out / f'{kind}.html'
        html.write_text(''.join(page), 'utf-8')
        per = 1480 // (352 if kind in ('large', 'money', 'pool', 'lane', 'tyulya') else 172)
        rows = -(-(len(page) - 1) // per)
        high = 40 + rows * ((357 if kind == 'large' else 160) + 40)
        subprocess.run([chrome, '--headless=new', '--no-sandbox', '--disable-gpu', '--hide-scrollbars', '--allow-file-access-from-files', '--force-device-scale-factor=2',
                        f'--window-size=1510,{high}', f'--screenshot={out / (kind + ".png")}', html.as_uri()], check=True, capture_output=True)
        print(kind, len(page) - 1)


main()
