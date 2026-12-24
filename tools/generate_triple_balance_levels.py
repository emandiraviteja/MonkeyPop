"""Render validated Moving Double Balance boards 2201–2230."""
import random
from generate_balance_levels import make_level

SELECTED = {2201: (500, 27), 2202: (500, 36), 2203: (500, 16), 2204: (500, 18), 2205: (500, 27), 2206: (500, 44), 2207: (502, 36), 2208: (500, 32), 2209: (500, 21), 2210: (502, 29), 2211: (501, 30), 2212: (500, 24), 2213: (502, 29), 2214: (507, 42), 2215: (501, 27), 2216: (503, 47), 2217: (501, 37), 2218: (500, 26), 2219: (501, 32), 2220: (500, 89), 2221: (501, 39), 2222: (505, 32), 2223: (500, 24), 2224: (500, 44), 2225: (500, 42), 2226: (511, 48), 2227: (506, 26), 2228: (505, 31), 2229: (513, 25), 2230: (500, 57)}


def render():
    blocks = []
    shapes = set()
    for n, (variant, moves) in sorted(SELECTED.items()):
        i = n - 2201
        rows, _, count = make_level(i, variant)
        shape = ''.join('0' if c == '0' else '1' for row in rows for c in row)
        assert shape not in shapes
        shapes.add(shape)
        rng = random.Random(220100 + i * 7919 + variant)
        palette = sorted(set(''.join(rows)) - {'0'})
        queue = ''
        while len(queue) < moves * 2:
            rng.shuffle(palette)
            queue += ''.join(palette)
        blocks.append(f"""    <!-- Moving Double Balance {i + 1} -->
    <level{n}>
        <level_type>triple_balance</level_type>
        <target>{count}</target>
        <aim_percent>{20 if i < 10 else 10}</aim_percent>
        <player>{queue[:moves*2]}</player>
        <bubble>
""" + ''.join(f"            {row}\n" for row in rows) + f"""        </bubble>
    </level{n}>
""")
    return ''.join(blocks)


if __name__ == '__main__':
    print(render(), end='')
