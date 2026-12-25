"""Deterministic collect boards with enclosed items and gradual difficulty."""
import random
from collections import deque
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

PALETTE = 'rybgpk'


def is_ceiling_connected(rows):
    """Match BubbleSystem's staggered six-neighbor grid and floater rule."""
    board = ''.join(rows)
    occupied = {i for i, bubble in enumerate(board) if bubble != '0'}
    connected = {i for i in occupied if i < 11}
    pending = deque(connected)
    while pending:
        index = pending.popleft()
        row, col = divmod(index, 11)
        neighbors = [(row, col - 1), (row, col + 1)]
        for adjacent_row in (row - 1, row + 1):
            neighbors.extend(((adjacent_row, col),
                              (adjacent_row, col + (-1 if row % 2 == 0 else 1))))
        for adjacent_row, adjacent_col in neighbors:
            neighbor = adjacent_row * 11 + adjacent_col
            if (0 <= adjacent_row < len(rows) and 0 <= adjacent_col < 11
                    and neighbor in occupied and neighbor not in connected):
                connected.add(neighbor)
                pending.append(neighbor)
    return bool(occupied) and connected == occupied


def make_level(number, variant=0):
    index = number - 101
    rng = random.Random(101150 + number * 7919 + variant * 104729)
    height = 7 + index // 13
    colors = PALETTE[:3 + index // 17]
    target = 5 + index // 5
    family = index % 8
    rows = []
    for row in range(height):
        cells = []
        for col in range(11):
            # Keep a broad roof and multiple support routes. Lower rows form
            # terraces, arches, windows, and offset channels.
            if row < 2:
                occupied = col in range(1, 10)
            elif family == 0:
                occupied = 1 + row % 3 <= col <= 9 - row % 2
            elif family == 1:
                occupied = col in range(1, 10) and not (row > 3 and col in (2, 8))
            elif family == 2:
                occupied = col in range(2, 9) or (row % 2 == 0 and col in (1, 9))
            elif family == 3:
                occupied = 1 <= col <= 9 and not (row > 3 and col in (1, 9) and row % 2)
            elif family == 4:
                occupied = 2 <= col <= 8 or (row % 3 == 0 and col in (1, 9))
            elif family == 5:
                occupied = 1 <= col <= 9 and not (row > 4 and col == 1 + row % 2)
            elif family == 6:
                occupied = 1 <= col <= 9 and not (row > 3 and col == 9 - row % 2)
            else:
                occupied = 2 <= col <= 9 if row % 2 else 1 <= col <= 8
            if row > 3 and col in (1, 9) and (row + index) % 4 == 0:
                occupied = False
            if row >= 3 and col in (1, 2, 8, 9) and rng.random() < 0.24:
                occupied = False
            # Broad color bands contain pairs/triples, with changing seams.
            band = (col + (row // 2) * (1 + index % 2) + index % 3) // 3
            cells.append(colors[band % len(colors)] if occupied else '0')
        rows.append(cells)

    windows = [(r, c) for r in range(4, height) for c in (2, 3, 7, 8)
               if rows[r][c] != '0' and rows[r][c - 1] != '0' and rows[r][c + 1] != '0']
    rng.shuffle(windows)
    for r, c in windows[:2 + index // 15]:
        rows[r][c] = '0'

    candidates = [(r, c) for r in range(2, height - 1) for c in range(3, 8)
                  if rows[r][c] != '0' and rows[r - 1][c] != '0'
                  and rows[r][c - 1] != '0' and rows[r][c + 1] != '0']
    rng.shuffle(candidates)
    # Spread collectibles through several interior rows.
    selected = []
    for cell in candidates:
        if all(abs(cell[0] - old[0]) + abs(cell[1] - old[1]) >= 2 for old in selected):
            selected.append(cell)
            if len(selected) == target:
                break
    if len(selected) < target:
        for cell in candidates:
            if cell not in selected:
                selected.append(cell)
                if len(selected) == target:
                    break
    assert len(selected) == target, number
    for r, c in selected:
        rows[r][c] = 'x'
    # Fixed, color-balanced queue with a gradually tighter budget.
    available_colors = [color for color in colors if any(color in row for row in rows)]
    turns = 21 - index // 12
    queue = []
    while len(queue) < turns:
        batch = list(available_colors)
        rng.shuffle(batch)
        queue.extend(batch)
    return [''.join(row) for row in rows], ''.join(queue[:turns]), target


def render():
    blocks = []
    shapes = set()
    for number in range(101, 151):
        original_rows, original_queue, _ = make_level(number)
        original_size = sum(cell != '0' for row in original_rows for cell in row)
        for variant in range(5000):
            rows, queue, target = make_level(number, variant)
            shape = ''.join('0' if x == '0' else '1' for row in rows for x in row)
            size = sum(cell != '0' for row in rows for cell in row)
            if (is_ceiling_connected(rows) and shape not in shapes
                    and abs(size - original_size) <= 3
                    and all(color in ''.join(rows) for color in original_queue)):
                break
        else:
            raise ValueError(f'No connected, distinct variant for level {number}')
        queue = original_queue
        shapes.add(shape)
        tutorial = '        <level_tutorial>collect_items</level_tutorial>\n' if number == 101 else ''
        blocks.append(f'''    <!-- Collect {number - 100} -->
    <level{number}>
        <level_type>collect</level_type>
{tutorial}        <target>{target}</target>
        <player>{queue}</player>
        <bubble>
''' + ''.join(f'            {row}\n' for row in rows) + f'''        </bubble>
    </level{number}>
''')
    return ''.join(blocks)


if __name__ == '__main__':
    if '--check' in sys.argv:
        xml = ET.parse(Path(__file__).resolve().parents[1] / 'app/src/main/assets/data.xml').getroot()
        generated = ET.fromstring('<levels>' + render() + '</levels>')
        changed = 0
        for number in range(101, 151):
            actual = xml.find(f'level{number}')
            expected = generated.find(f'level{number}')
            original_rows, original_queue, original_target = make_level(number)
            assert actual is not None and expected is not None
            for tag in ('target', 'player', 'bubble'):
                assert actual.find(tag).text.strip() == expected.find(tag).text.strip(), (number, tag)
            rows = actual.find('bubble').text.split()
            assert actual.find('target').text.strip() == str(original_target)
            assert actual.find('player').text.strip() == original_queue
            assert len(rows) == len(original_rows) and is_ceiling_connected(rows)
            assert abs(sum(c != '0' for row in rows for c in row) -
                       sum(c != '0' for row in original_rows for c in row)) <= 3
            changed += rows != original_rows
        print(f'validated 50 collect levels; repaired boards: {changed}')
    else:
        print(render(), end='')
