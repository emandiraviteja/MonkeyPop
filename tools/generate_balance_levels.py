"""Generate the authored Balance boards 2081–2110 deterministically."""
import random

SELECTED_VARIANTS = {2081: 1, 2082: 1, 2083: 0, 2084: 0, 2085: 0, 2086: 0, 2087: 0, 2088: 0, 2089: 1, 2090: 2, 2091: 1, 2092: 2, 2093: 0, 2094: 1, 2095: 0, 2096: 16, 2097: 3, 2098: 0, 2099: 8, 2100: 8, 2101: 1, 2102: 2, 2103: 1, 2104: 7, 2105: 68, 2106: 17, 2107: 5, 2108: 2, 2109: 35, 2110: 19}

WIDTH = 11
OFFSETS = ((-2, 0), (2, 0), (-1, -1), (1, -1), (-1, 1), (1, 1))


def adjacent(p):
    x, y = p
    return [(x + dx, y + dy) for dx, dy in OFFSETS]


def connected(cells):
    seen = {min(cells, key=lambda p: (p[1], p[0]))}
    todo = list(seen)
    while todo:
        for q in adjacent(todo.pop()):
            if q in cells and q not in seen:
                seen.add(q)
                todo.append(q)
    return len(seen) == len(cells)


def make_level(i, variant=0):
    rng = random.Random(208100 + i * 7919 + variant * 104729)
    height = 5 + i // 15 + (i % 2)
    cells = set()
    for row in range(height):
        cols = set(range(11)) if row % 2 == 0 else set(range(1, 10))
        if row >= 2:
            family = i % 6
            if family == 0:
                cut = 1 + (row // 2 + i // 6) % 3
                cols.difference_update((cut, 10 - cut))
            elif family == 1:
                if row % 3 != 0:
                    cols.difference_update((2, 3, 7, 8))
                else:
                    cols.difference_update((0, 10))
            elif family == 2:
                cut = 1 + (row + i // 6) % 4
                cols.difference_update((cut, 10 - cut))
                if row % 3 == 0:
                    cols.discard(5)
            elif family == 3:
                if row % 2:
                    cols.difference_update((1, 2, 8, 9))
                else:
                    cols.difference_update((3, 7))
            elif family == 4:
                cut = 1 + (row // 2 + 2 * (i // 6)) % 4
                cols.difference_update((cut, 10 - cut))
                if row % 4 == 0:
                    cols.difference_update((0, 10))
            else:
                if row % 3 in (0, 1):
                    cols.difference_update((2, 4, 6, 8))
                else:
                    cols.difference_update((0, 10))
        cells.update((2 * col + row % 2, row) for col in cols)
    for row in range(2, height):
        if rng.random() < 0.65:
            col = rng.randrange(1, 5)
            cells.discard((2 * col + row % 2, row))
            cells.discard((2 * (10 - col) + row % 2, row))
    if not connected(cells):
        missing = [(col, row) for row in range(2, height) for col in range(1, 5)
                   if (2 * col + row % 2, row) not in cells]
        rng.shuffle(missing)
        for col, row in missing:
            cells.update(((2 * col + row % 2, row), (2 * (10 - col) + row % 2, row)))
            if connected(cells):
                break
    assert connected(cells), i
    # Mirror matching pairs so both sides offer a corresponding recovery move.
    groups = []
    for row in range(height):
        cols = [col for col in range(5) if (2 * col + row % 2, row) in cells]
        while cols:
            col = cols.pop(0)
            pair = [col]
            if cols and cols[0] == col + 1 and rng.random() < 0.9:
                pair.append(cols.pop(0))
            groups.append([[(2 * c + row % 2, row) for c in pair],
                           [(2 * (10 - c) + row % 2, row) for c in pair]])
        if (10 + row % 2, row) in cells:
            groups.append([[(10 + row % 2, row)]])
    palette = "rybg" if i < 10 else "rybgp" if i < 23 else "rybgpk"
    board = {}
    for mirrored in groups:
        points = [p for group in mirrored for p in group]
        forbidden = {board[q] for p in points for q in adjacent(p) if q in board}
        choices = [c for c in palette if c not in forbidden]
        if not choices:
            choices = [c for c in "rybgpk" if c not in forbidden]
        if not choices:
            raise ValueError(f"No color for {i}")
        color = rng.choice(choices)
        for p in points:
            board[p] = color
    rows = [''.join(board.get((2 * col + row % 2, row), '0') for col in range(WIDTH))
            for row in range(height)]
    left = sum(row[:5].count('0') for row in rows)
    assert all(row[:5].count('0') == row[6:].count('0') for row in rows)
    count = len(board)
    turns = round(count * (1.15 - i * 0.002))
    used = [c for c in palette if c in board.values()]
    queue = []
    while len(queue) < turns:
        cycle = used[:]
        rng.shuffle(cycle)
        queue.extend(cycle)
    return rows, ''.join(queue[:turns]), count


def render():
    blocks, shapes = [], set()
    for i in range(30):
        rows, queue, count = make_level(i, SELECTED_VARIANTS[2081 + i])
        shape = ''.join('0' if c == '0' else '1' for row in rows for c in row)
        assert shape not in shapes, i
        shapes.add(shape)
        n = 2081 + i
        kind = "balance_scales" if i < 10 else "balance_scales_tight"
        aim = 60 if i < 5 else 40 if i < 15 else 20 if i < 23 else 10
        blocks.append(f"""    <!-- Balance the Scales {i + 1} -->
    <level{n}>
        <level_type>{kind}</level_type>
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
