"""Generate Moving Balance levels 2141–2160; verify with MovingBalanceBoardsTest."""
from generate_balance_levels import make_level

# Each candidate uses a separate seed from the original Balance levels.
VARIANTS = {2141: 100, 2142: 103, 2143: 105, 2144: 100, 2145: 100, 2146: 102, 2147: 100, 2148: 101, 2149: 104, 2150: 100, 2151: 100, 2152: 103, 2153: 105, 2154: 103, 2155: 100, 2156: 102, 2157: 102, 2158: 102, 2159: 100, 2160: 102}


def render():
    blocks, shapes = [], set()
    for i in range(20):
        n = 2141 + i
        variant = VARIANTS.get(n, 100)
        rows, queue, count = make_level(i, variant)
        shape = ''.join('0' if c == '0' else '1' for row in rows for c in row)
        if shape in shapes:
            raise ValueError(f"Duplicate shape {n}")
        shapes.add(shape)
        aim = 40 if i < 5 else 25 if i < 12 else 15
        blocks.append(f"""    <!-- Moving Balance {i + 1} -->
    <level{n}>
        <level_type>moving_balance</level_type>
        <target>{count}</target>
        <aim_percent>{aim}</aim_percent>
        <player>{queue}</player>
        <bubble>
""" + ''.join(f"            {row}\n" for row in rows) + f"""        </bubble>
    </level{n}>
""")
    return ''.join(blocks)


if __name__ == '__main__':
    print(render(), end='')
