# Лист 1: яркие виджеты. Запуск: python3 yarkie.py > yarkie.html (рядом — tyulya.py и scenes.py, снимки нынешних — в папке w).
from scenes import pool, lane, tyulya, steps, day, payday

CSS = '''*{box-sizing:border-box;margin:0}body{font-family:Roboto,sans-serif;color:#15171A;background:linear-gradient(170deg,#E4EBF3,#C9D5E3);width:856px;padding:34px 34px 30px}
h1{font-size:34px;font-weight:800;letter-spacing:-.7px}.sub{font-size:18px;color:#3C444E;margin-top:4px}
.g{display:grid;grid-template-columns:380px 380px;gap:24px 28px;margin-top:24px}.c svg{display:block;width:100%;height:auto;filter:drop-shadow(0 7px 12px #1b2a4433)}.c p{font-size:16.5px;color:#2B323B;margin:9px 4px 0;line-height:1.3}.c b{color:#15171A}
.s{display:grid;grid-template-columns:repeat(4,176px);gap:28px;margin-top:24px}.old{margin-top:28px;padding-top:18px;border-top:2px solid #15171a22;display:flex;gap:12px;align-items:center}.old img{height:62px;display:block}.old b{font-size:17px;margin-right:4px}.wd text{font-family:Roboto,sans-serif}'''
c = lambda svg, name, note: f'<div class="c">{svg}<p><b>{name}</b>{" · " + note if note else ""}</p></div>'
big = [
    c(pool(), 'Бассейн плана', 'вода поднимается к отметке'),
    c(lane(), 'Дорожка', 'Тюля плывёт вместе с тренировкой'),
    c(tyulya('train'), 'Тюля', 'идёт тренировка'),
    c(tyulya('soon'), 'Тюля', 'скоро следующая'),
    c(tyulya('rest'), 'Тюля', 'перерыв днём'),
    c(tyulya('sleep'), 'Тюля', 'день закончен'),
    c(tyulya('win'), 'Тюля', 'план выполнен'),
    c(pool(38, sub='38 % плана', big='68 200 ₽', mood='hello'), 'Бассейн', 'в начале месяца'),
]
small = [c(steps(), 'Бонус', 'ступени'), c(day(), 'День', 'утро'), c(day(18.5, '+11 500 ₽', '10 из 12'), 'День', 'вечер'), c(payday(), 'До получки', '')]
old = ''.join(f'<img src="w/b-{n}.png">' for n in ('pool', 'lane', 'tyulya', 'bonus', 'day', 'payday'))
if __name__ == '__main__':
    print(f'<!doctype html><html lang="ru"><meta charset="utf-8"><title>Яркие виджеты — новый макет</title><style>{CSS}</style><h1>Яркие виджеты</h1><div class="sub">Сцена на весь виджет. Тюля меняется вместе с вашим днём</div><div class="g">{"".join(big)}</div><div class="s">{"".join(small)}</div><div class="old"><b>Сейчас</b>{old}</div></html>')
