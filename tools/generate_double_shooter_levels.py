"""Deterministic authored Double Shooter boards for levels 2021–2050."""
import random

OFFSETS = ((-2, 0), (2, 0), (-1, -1), (1, -1), (-1, 1), (1, 1))


def neighbors(p):
    return [(p[0] + x, p[1] + y) for x, y in OFFSETS]


def connected(cells):
    seen = {min(cells, key=lambda p: (p[1], p[0]))}
    todo = list(seen)
    while todo:
        for p in neighbors(todo.pop()):
            if p in cells and p not in seen:
                seen.add(p)
                todo.append(p)
    return len(seen) == len(cells)


def make_level(i, variant=0):
    rng = random.Random(202100 + 7919 * i)
    height = (9 + (i % 5) + (i // 10) % 2) if i >= 30 else 11 + i // 5 + (i % 3)
    cells = set()
    for row in range(height):
        width = 10 if row % 2 else 11
        cols = set(range(width))
        if row >= 2:
            # Six families of wide channels, arches and alternating terraces.
            family = i % 6
            phase = (row + i // 6) % 6
            if family == 0:
                center = 3 + (row // 2 + i // 6) % 4
                if row % 4 in (2, 3):
                    cols.difference_update((center, center + 1))
            elif family == 1:
                cut = 1 + (row // 2 + i // 6) % 3
                if row % 4 in (2, 3):
                    cols.difference_update(range(cut, cut + 2))
                if row % 6 == 0:
                    cols.discard(0)
            elif family == 2:
                if phase in (2, 3):
                    cols.difference_update((3, 4, 6, 7))
                elif phase == 5:
                    cols.discard(0)
                    cols.discard(width - 1)
            elif family == 3:
                if phase in (1, 2):
                    cols.difference_update((2, 3))
                if phase in (4, 5):
                    cols.difference_update((width - 4, width - 3))
            elif family == 4:
                if row % 4 in (2, 3):
                    center = 2 + (row // 4 + i // 6) % 5
                    cols.difference_update((center, center + 1))
                if row % 5 == 0:
                    cols.difference_update((0, width - 1))
            else:
                if phase in (2, 3):
                    cols.difference_update((4, 5))
                if phase == 4:
                    cols.difference_update((0, width - 1))
            # Narrow the bottom without creating a single hanging bridge.
            if row == height - 1:
                trim = 1 + (i // 6) % 2
                cols.difference_update(range(trim))
                cols.difference_update(range(width - trim, width))
        cells.update((2 * col + row % 2, row) for col in cols)
    if i >= 30:
        # Offset small interior windows to distinguish timed layouts.
        window_rng = random.Random(97001 + i * 137 + variant * 7919)
        candidates = sorted(p for p in cells if 2 <= p[1] < height - 2 and
                            sum(q in cells for q in neighbors(p)) == 6)
        window_rng.shuffle(candidates)
        for p in candidates[:2 + variant % 4]:
            cells.discard(p)
    assert connected(cells)
    # Widen narrow bridges until no single bubble supports a section.
    for _ in range(30):
        bridge = next((p for p in sorted(cells) if not connected(cells - {p})), None)
        if bridge is None:
            break
        row = bridge[1]
        for q in neighbors(bridge):
            x, y = q
            if 0 <= y < height and 0 <= x < (20 if y % 2 else 22) and x % 2 == y % 2:
                cells.add(q)
    assert all(connected(cells - {p}) for p in cells), i
    colors = "rybgpk"[:5 if i < 5 else 6]
    seeds = []
    for row in range(0, height + 2, 2):
        for x in range(0, 22, 5):
            near = sorted(p for p in cells if abs(p[0] - x) <= 2 and abs(p[1] - row) <= 1)
            if not near:
                continue
            p = rng.choice(near)
            options = [c for c in colors if all(c != c2 or abs(p[0]-q[0])+abs(p[1]-q[1]) > 6
                                                for q, c2 in seeds)]
            seeds.append((p, rng.choice(options or list(colors))))
    def distance(p, q):
        return (p[0] - q[0]) ** 2 + 3 * (p[1] - q[1]) ** 2
    board = {p: min(seeds, key=lambda s: distance(p, s[0]))[1] for p in sorted(cells)}
    # Every color region should have a useful matching cluster.
    for p in sorted(cells):
        same = sum(board.get(q) == board[p] for q in neighbors(p))
        if same == 0:
            nearby = [q for q in neighbors(p) if q in board]
            best = max(nearby, key=lambda q: (sum(board.get(n) == board[q] for n in neighbors(q)), q))
            board[p] = board[best]
    rows = [''.join(board.get((2 * col + row % 2, row), '0') for col in range(11))
            for row in range(height)]
    used = [c for c in colors if c in board.values()]
    assert len(used) == len(colors)
    # One turn fires two shots. Later boards have a tighter shot budget.
    turns = round(len(cells) * (0.33 - i * 0.0015 if i < 30 else 0.22 - (i - 30) * 0.0007))
    queue = []
    while len(queue) < turns * 2:
        cycle = used[:]
        rng.shuffle(cycle)
        queue.extend(cycle)
    return rows, ''.join(queue[:turns * 2]), len(cells)


def render():
    blocks, silhouettes = [], set()
    for i in range(30):
        rows, queue, count = make_level(i)
        shape = tuple(''.join('0' if c == '0' else '1' for c in row) for row in rows)
        assert shape not in silhouettes, i
        silhouettes.add(shape)
        number = 2021 + i
        tutorial = '        <level_tutorial>double_shooter</level_tutorial>\n' if i == 0 else ''
        blocks.append(f"""    <!-- Double Shooter {i + 1} -->
    <level{number}>
        <level_type>double_shooter</level_type>
{tutorial}        <target>{count}</target>
        <aim_percent>{40 if i < 10 else 20 if i < 20 else 10}</aim_percent>
        <player>{queue}</player>
        <bubble>
""" + ''.join(f"            {row}\n" for row in rows) + f"""        </bubble>
    </level{number}>
""")
    return ''.join(blocks)


def render_timed():
    blocks, silhouettes = [], set()
    def shape_of(rows):
        return tuple('0' if c == '0' else '1' for row in rows for c in row)
    for i in range(30):
        silhouettes.add(shape_of(make_level(i)[0]))
    for i in range(30, 60):
        for variant in range(100):
            rows, queue, count = make_level(i, variant)
            shape = shape_of(rows)
            if shape not in silhouettes:
                break
        else:
            raise ValueError(f"No unique layout for {i}")
        silhouettes.add(shape)
        number = 2051 + i - 30
        blocks.append(f"""    <!-- Timed Double Shooter {i - 29} -->
    <level{number}>
        <level_type>double_shooter</level_type>
        <time_limit>30</time_limit>
        <target>{count}</target>
        <aim_percent>{20 if i < 40 else 10}</aim_percent>
        <player>{queue}</player>
        <bubble>
""" + ''.join(f"            {row}\n" for row in rows) + f"""        </bubble>
    </level{number}>
""")
    return ''.join(blocks)


if __name__ == '__main__':
    import sys
    print(render_timed() if '--timed' in sys.argv else render(), end='')
