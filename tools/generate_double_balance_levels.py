"""Deterministic Double Balance boards 2161–2200. Validate with DoubleBalanceBoardsTest."""
from generate_balance_levels import make_level

VARIANTS = {2161: 300, 2162: 301, 2163: 300, 2164: 300, 2165: 306, 2166: 200, 2167: 304, 2168: 200, 2169: 200, 2170: 200, 2171: 303, 2172: 301, 2173: 301, 2174: 301, 2175: 201, 2176: 301, 2177: 200, 2178: 200, 2179: 200, 2180: 310, 2181: 200, 2182: 301, 2183: 200, 2184: 304, 2185: 346, 2186: 318, 2187: 307, 2188: 304, 2189: 308, 2190: 301, 2191: 304, 2192: 201, 2193: 202, 2194: 201, 2195: 201, 2196: 201, 2197: 201, 2198: 202, 2199: 201, 2200: 201}


# Reference solution length plus a small recovery margin.
TURN_BUDGETS = {2161: 38, 2162: 25, 2163: 27, 2164: 26, 2165: 24, 2166: 26, 2167: 21, 2168: 22, 2169: 15, 2170: 24, 2171: 23, 2172: 37, 2173: 29, 2174: 35, 2175: 23, 2176: 31, 2177: 43, 2178: 31, 2179: 35, 2180: 68, 2181: 51, 2182: 40, 2183: 38, 2184: 55, 2185: 30, 2186: 42, 2187: 41, 2188: 37, 2189: 31, 2190: 38, 2191: 32, 2192: 37, 2193: 23, 2194: 33, 2195: 25, 2196: 28, 2197: 22, 2198: 33, 2199: 25, 2200: 40}


def board(i, variant):
    rows, queue, count = make_level(i % 30, variant)
    # Two shots per turn; retain a deterministic, even queue.
    colors = ''.join(dict.fromkeys(''.join(rows).replace('0', '')))
    import random
    rng = random.Random(216100 + i * 7919 + variant * 104729)
    shots = 2 * round(count * (1.30 - i * 0.004))
    queue = ''
    while len(queue) < shots:
        cycle = list(colors)
        rng.shuffle(cycle)
        queue += ''.join(cycle)
    shots = min(shots, TURN_BUDGETS.get(2161 + i, shots // 2) * 2)
    return rows, queue[:shots], count


def render():
    blocks, shapes = [], set()
    for i in range(40):
        n = 2161 + i
        rows, queue, count = board(i, VARIANTS.get(n, 200))
        shape = ''.join('0' if c == '0' else '1' for row in rows for c in row)
        if shape in shapes:
            raise ValueError(f"Duplicate shape {n}")
        shapes.add(shape)
        blocks.append(f"""    <!-- Double Balance {i + 1} -->
    <level{n}>
        <level_type>double_balance</level_type>
        <target>{count}</target>
        <aim_percent>{40 if i < 8 else 20 if i < 24 else 10}</aim_percent>
        <player>{queue}</player>
        <bubble>
""" + ''.join(f"            {row}\n" for row in rows) + f"""        </bubble>
    </level{n}>
""")
    return ''.join(blocks)


if __name__ == '__main__':
    print(render(), end='')
