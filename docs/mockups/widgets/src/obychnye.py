# Лист 2: обычные виджеты, слева днём, справа ночью. Запуск: python3 obychnye.py > obychnye.html (рядом — plain.py, снимки — в папке w).
from plain import DAY, NIGHT, medium, month, now, large

CSS = '''*{box-sizing:border-box;margin:0}body{font-family:Roboto,sans-serif;width:856px;display:grid;grid-template-columns:428px 428px;background:#0D1424}
.col{padding:34px 24px 30px 24px}.d{background:linear-gradient(170deg,#D3E2F0,#B9CDE2);color:#15171A}.n{background:linear-gradient(170deg,#1A2338,#0B101C);color:#F1EEE7}
h1{font-size:34px;font-weight:800;letter-spacing:-.7px}.sub{font-size:18px;margin-top:4px;opacity:.85}.c{margin-top:22px}.c svg{display:block;width:100%;height:auto;filter:drop-shadow(0 7px 12px #0b152a40)}.c p{font-size:16.5px;margin:9px 4px 0;line-height:1.3}
.two{display:grid;grid-template-columns:1fr 1fr;gap:20px}.old{grid-column:1/3;background:#E4EBF3;color:#15171A;padding:18px 24px;display:flex;gap:16px;align-items:center}.old b{font-size:17px;margin-right:4px}.old img{height:96px;display:block}.wd text{font-family:Roboto,sans-serif}'''
c = lambda svg, name, note: f'<div class="c">{svg}<p><b>{name}</b> · {note}</p></div>'


def col(p, cls, title, sub):
    return (f'<div class="col {cls}"><h1>{title}</h1><div class="sub">{sub}</div>'
            + c(medium(p), 'Деньги', 'как рос месяц и дойдёт ли до плана')
            + '<div class="two">' + c(month(p), 'Месяц', 'темнее — больше заработано' if cls == 'd' else 'ярче — больше заработано') + c(now(p), 'Сейчас', 'время бежит по краю') + '</div>'
            + c(large(p), 'Большой', 'деньги, весь день лентой, кто сейчас и дальше') + '</div>')


if __name__ == '__main__':
    old = ''.join(f'<img src="w/s-{n}.png">' for n in ('medium', 'month', 'now')) + '<img src="w/s-large.png" style="height:150px">'
    print(f'<!doctype html><html lang="ru"><meta charset="utf-8"><title>Обычные виджеты — новый макет</title><style>{CSS}</style>' + col(DAY, 'd', 'Обычные: днём', 'Светлая бумага, как в приложении') + col(NIGHT, 'n', 'Ночью', 'Тёмные, глаза не слепят') + f'<div class="old"><b>Сейчас</b>{old}</div></html>')
