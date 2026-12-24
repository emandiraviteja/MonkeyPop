"""Deterministic Moving Launcher boards 2111–2140. Validate with MovingLauncherBoardsTest."""
import random

WIDTH = 11
VARIANTS = {2117: 1}


def neighbors(cell):
    r, c = cell
    offsets = ((0, -1), (0, 1), (-1, -1), (-1, 0), (1, -1), (1, 0)) if r % 2 == 0 else (
        (0, -1), (0, 1), (-1, 0), (-1, 1), (1, 0), (1, 1))
    return [(r + dr, c + dc) for dr, dc in offsets]


def connected(cells):
    seen = {min(cells)}
    pending = list(seen)
    while pending:
        for cell in neighbors(pending.pop()):
            if cell in cells and cell not in seen:
                seen.add(cell)
                pending.append(cell)
    return len(seen) == len(cells)


def reinforce(cells, height):
    """Prevent a single support bubble from dropping a large section."""
    valid = {(r, c) for r in range(height) for c in range(11 if r % 2 == 0 else 10)}
    while True:
        worst = None
        for cut in sorted(cells):
            rooted = {p for p in cells if p[0] == 0 and p != cut}
            pending = list(rooted)
            while pending:
                for p in neighbors(pending.pop()):
                    if p in cells and p != cut and p not in rooted:
                        rooted.add(p)
                        pending.append(p)
            detached = cells - rooted - {cut}
            if len(detached) > max(3, len(cells) // 20) and (worst is None or len(detached) > len(worst[1])):
                worst = rooted, detached, cut
        if worst is None:
            return
        rooted, detached, cut = worst
        choices = [p for p in valid - cells if any(q in rooted for q in neighbors(p))
                   and any(q in detached for q in neighbors(p))]
        if not choices:
            # Restore a neighbor of the detached section toward the ceiling.
            choices = [p for p in valid - cells if any(q in detached for q in neighbors(p))
                       and p[0] <= cut[0]]
        if not choices:
            raise ValueError("Cannot reinforce board")
        cells.add(min(choices, key=lambda p: (p[0], p[1])))


def make_level(i, variant=0):
    rng = random.Random(211100 + i * 7919 + variant * 104729)
    height = 7 + i // 12 + (i % 3 == 0)
    cells = set()
    for r in range(height):
        valid = set(range(11 if r % 2 == 0 else 10))
        cols = set(valid)
        family = i % 10
        if r >= 2:
            wave = (r + i // 10) % 4
            if family == 0:  # zigzag terraces
                cols -= {0, 1, 2} if wave in (0, 1) else {8, 9, 10}
            elif family == 1:  # twin channels
                cols -= {3, 4, 7} if wave < 2 else {2, 6, 7}
            elif family == 2:  # arch windows
                cols -= {4, 5, 6} if wave in (1, 2) else {0, 10}
            elif family == 3:  # alternating wings
                cols -= {2, 3, 4} if wave % 2 else {6, 7, 8}
            elif family == 4:  # staircase
                cols -= set(range(max(0, 4 - r // 2))) if i % 2 else set(range(7 + r // 3, 11))
                cols -= {5} if wave == 2 else set()
            elif family == 5:  # diamond cavities
                cols -= {4, 5, 6} if wave == 2 else {3, 7} if wave == 1 else {0, 10}
            elif family == 6:  # interlocking teeth
                cols -= {1, 3, 7, 9} if wave % 2 else {2, 5, 8}
            elif family == 7:  # offset vaults
                cols -= {1, 2, 5} if wave < 2 else {5, 8, 9}
            elif family == 8:  # split crown
                cols -= {4, 5, 6} if wave != 0 else {1, 9}
            else:  # staggered spiral
                cut = 2 + (r + i // 10) % 6
                cols -= {cut, cut + 1, 0 if r % 2 else 10}
        cells.update((r, c) for c in cols & valid)
    if not connected(cells):
        # Restore cells along the middle to connect every row and both wings.
        for r in range(height):
            cells.update((r, c) for c in (4, 5, 6))
    if not connected(cells):
        raise ValueError(i)

    # Carve small windows while preserving multiple connections.
    candidates = sorted(cell for cell in cells if cell[0] >= 2)
    rng.shuffle(candidates)
    removed = 0
    for cell in candidates:
        if sum(n in cells for n in neighbors(cell)) < 4:
            continue
        cells.remove(cell)
        if not connected(cells):
            cells.add(cell)
            continue
        removed += 1
        if removed >= 2 + i // 10:
            break

    reinforce(cells, height)

    palette = "rybg" if i < 8 else "rybgp" if i < 19 else "rybgpk"
    # Connected pairs/triples offer matches from different launcher positions.
    remaining = set(cells)
    groups = []
    while remaining:
        first = min(remaining)
        remaining.remove(first)
        group = [first]
        candidates = [q for q in neighbors(first) if q in remaining]
        rng.shuffle(candidates)
        for q in candidates[:rng.choice((1, 1, 2))]:
            group.append(q)
            remaining.remove(q)
        groups.append(group)
    board = {}
    for group in groups:
        forbidden = {board[q] for p in group for q in neighbors(p) if q in board}
        choices = [c for c in palette if c not in forbidden] or list(palette)
        color = rng.choice(choices)
        board.update((p, color) for p in group)
    rows = [''.join(board.get((r, c), '0') for c in range(WIDTH)) for r in range(height)]
    count = len(cells)
    turns = round(count * (1.18 - i * 0.004))
    colors = [c for c in palette if c in board.values()]
    queue = []
    while len(queue) < turns:
        cycle = colors[:]
        rng.shuffle(cycle)
        queue.extend(cycle)
    return rows, ''.join(queue[:turns]), count


def render():
    blocks, shapes = [], set()
    for i in range(30):
        rows, queue, count = make_level(i, VARIANTS.get(2111 + i, 0))
        shape = ''.join('0' if c == '0' else '1' for row in rows for c in row)
        assert shape not in shapes, i
        shapes.add(shape)
        n = 2111 + i
        aim = 60 if i < 5 else 40 if i < 15 else 20 if i < 23 else 10
        blocks.append(f"""    <!-- Moving Launcher {i + 1} -->
    <level{n}>
        <level_type>moving_launcher</level_type>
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
