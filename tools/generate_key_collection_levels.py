"""Build the authored Key Collection boards for levels 2001–2020."""
import random

# Inclusive column ranges per row. Each silhouette is designed independently.
MASKS = [
    "0-10/0-9/0-3,6-10/0-9/1-4,6-9/0-3,5-9/0-9/1-4,6-9/2-7",
    "1-9/0-9/0-4,6-10/0-3,5-9/0-9/2-6,8-10/1-5,7-9/0-9/3-7",
    "0-10/0-9/1-4,6-9/0-9/0-2,4-6,8-10/0-4,6-9/2-7/0-3,5-9/1-8/3-6",
    "0-10/0-9/0-5/2-7/4-9/3-8/1-6/0-4/0-9/2-7",
    "1-9/0-9/0-2,4-6,8-10/0-9/1-4,6-9/0-3,5-9/0-9/0-3,6-9/2-7",
    "0-10/0-9/0-3,7-10/0-4,6-9/1-8/0-3,5-10/0-9/2-5,7-9/0-3,5-8/1-7",
    "1-9/0-9/0-4,6-10/0-3,5-9/1-8/0-2,4-6,8-10/0-9/1-4,6-9/0-3,5-8/2-7/3-6",
    "0-10/0-9/2-8/1-9/0-4,6-10/0-9/0-3,5-9/1-8/3-6/0-4,6-9/1-8",
    "0-10/0-9/0-3,5-9/0-9/1-4,7-10/0-3,5-9/0-9/1-3,5-8/0-9/2-7/3-6",
    "1-9/0-9/0-3,7-10/0-4,5-9/2-7/0-3,5-9/0-9/0-4,7-10/0-9/2-5,7-9/1-7/3-6",
    "0-10/0-9/0-2,4-6,8-10/0-9/1-4,6-9/0-9/0-3,5-7/1-5,7-9/0-9/0-3,5-9/2-7/3-6",
    "0-10/0-9/0-4,6-10/0-3,5-9/0-9/2-6,8-10/1-5,7-9/0-9/0-3,5-9/1-8/0-4,6-9/2-7",
    "1-9/0-9/0-3,5-9/1-8/0-2,4-6,8-10/0-9/0-4,6-9/2-7/0-3,5-9/0-9/1-4,6-8/3-6",
    "0-10/0-9/1-4,6-9/0-9/0-2,5-7,9-10/0-3,4-9/1-8/0-3,5-10/0-9/1-4,6-9/0-3,5-8/2-7",
    "0-10/0-9/0-4,6-10/0-9/2-8/0-3,5-9/0-9/0-4,7-10/0-3,6-9/1-8/0-3,5-9/0-9/3-6",
    "1-9/0-9/0-2,4-6,8-10/0-9/0-4,6-9/1-8/0-3,5-10/0-9/2-7/0-3,5-9/0-9/1-4,6-9/2-7",
    "0-10/0-9/0-3,6-10/0-4,5-9/1-8/0-3,5-9/0-9/0-2,4-6,8-10/0-9/1-4,6-9/0-3,5-8/1-8/3-6",
    "0-10/0-9/1-4,6-9/0-9/0-3,5-7,9-10/0-9/0-4,6-9/0-9/0-3,5-9/1-8/0-3,5-10/0-9/2-7",
    "1-9/0-9/0-3,6-10/0-9/1-4,6-9/0-9/0-3,5-9/0-9/0-4,6-10/0-9/2-5,7-9/1-8/0-3,5-8/3-6",
    "0-10/0-9/0-3,5-7,9-10/0-9/0-4,6-9/0-9/1-4,6-9/0-9/0-3,5-10/0-9/0-4,6-9/1-8/0-3,5-8/2-7",
]

OFFSETS = ((-2, 0), (2, 0), (-1, -1), (1, -1), (-1, 1), (1, 1))

def neighbors(p):
    x, y = p
    return [(x + dx, y + dy) for dx, dy in OFFSETS]

def board_mask(spec):
    cells = set()
    for row, ranges in enumerate(spec.split('/')):
        for span in ranges.split(','):
            ends = [int(v) for v in span.split('-')]
            for col in range(ends[0], ends[-1] + 1):
                if row % 2 and col == 10:
                    continue
                cells.add((2 * col + row % 2, row))
    return cells

def component(start, cells):
    seen, todo = {start}, [start]
    while todo:
        for q in neighbors(todo.pop()):
            if q in cells and q not in seen:
                seen.add(q)
                todo.append(q)
    return seen

def make_level(index):
    rng = random.Random(87021 + index * 7919)
    mask = board_mask(MASKS[index])
    assert len(component(next(iter(mask)), mask)) == len(mask)
    colors = "rybgpk"[:min(6, 4 + index // 7)]
    # A staggered set of color regions makes match groups with irregular boundaries.
    seeds = []
    for y in range(0, max(p[1] for p in mask) + 2, 2):
        for x in range(0, 23, 5):
            candidates = [p for p in mask if abs(p[0] - x) <= 2 and abs(p[1] - y) <= 1]
            if candidates:
                seeds.append((rng.choice(sorted(candidates)), rng.choice(colors)))
    def distance(a, b):
        dx, dy = a[0] - b[0], a[1] - b[1]
        return dx * dx + 3 * dy * dy
    board = {p: min(seeds, key=lambda s: distance(p, s[0]))[1] for p in sorted(mask)}
    # Prefer exposed edges next to a real group of at least three matching bubbles.
    key_count = 2 + index // 5
    keys = []
    for _ in range(key_count):
        candidates = []
        for p in sorted(mask):
            if p[1] < 3 or board[p] not in colors: continue
            if any(distance(p, k) < 13 for k in keys): continue
            if not any(q not in mask for q in neighbors(p)): continue
            adjacent = {q for q in neighbors(p) if q in board and board[q] in colors}
            if any(len(component(q, {v for v in mask if board[v] == board[q] and v != p})) >= 3
                   for q in adjacent):
                candidates.append(p)
        assert candidates, (index, "no exposed key")
        p = max(candidates, key=lambda p: (p[1] * 0.8 + rng.random() * 5))
        board[p] = 'z'
        keys.append(p)
    # Put locks near internal color boundaries, away from the keys' immediate neighbors.
    gate_count = 3 + index // 4
    candidates = [p for p in sorted(mask) if p[1] >= 2 and board[p] in colors
                  and all(distance(p, k) >= 13 for k in keys)
                  and sum(q in mask for q in neighbors(p)) >= 5]
    rng.shuffle(candidates)
    gates = []
    for p in candidates:
        if all(distance(p, g) >= 9 for g in gates):
            board[p] = 'Z'
            gates.append(p)
            if len(gates) == gate_count: break
    assert len(gates) == gate_count
    height = max(p[1] for p in mask) + 1
    rows = [''.join(board.get((2 * col + row % 2, row), '0') for col in range(11))
            for row in range(height)]
    used = [c for c in colors if c in ''.join(rows)]
    # A deterministic queue, with every color represented in each initial cycle.
    shots = max(28, round(len(mask) * (0.48 - index * 0.003)))
    queue = []
    while len(queue) < shots:
        cycle = used[:]
        rng.shuffle(cycle)
        queue.extend(cycle)
    queue = ''.join(queue[:shots])
    return rows, queue, key_count, len(mask)

def render():
    blocks = []
    silhouettes = set()
    for i in range(20):
        rows, queue, keys, count = make_level(i)
        shape = tuple(''.join('1' if c != '0' else '0' for c in row) for row in rows)
        assert shape not in silhouettes, (i, "duplicate silhouette")
        silhouettes.add(shape)
        n = 2001 + i
        tutorial = '        <level_tutorial>key_collection</level_tutorial>\n' if i == 0 else ''
        blocks.append(f"""    <!-- Key Collection {i + 1}, {keys} keys -->
    <level{n}>
        <level_type>key_collection</level_type>
{tutorial}        <target>{count}</target>
        <aim_percent>{60 if i < 7 else 40 if i < 14 else 20}</aim_percent>
        <player>{queue}</player>
        <bubble>
""" + ''.join(f"            {row}\n" for row in rows) + f"""        </bubble>
    </level{n}>
""")
    return ''.join(blocks)

if __name__ == '__main__':
    print(render(), end='')
