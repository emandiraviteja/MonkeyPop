package com.ravlal.monkeypop.game.bubble

import java.util.ArrayDeque

/** Pure row-selection rules used by periodic board effects. */
internal object BubbleResolution {
    private const val POP_STAGGER_MILLIS = 35L
    private const val MAX_POP_STAGGER_DEPTH = 7

    fun popDelayMillis(depth: Int): Long =
        depth.coerceIn(0, MAX_POP_STAGGER_DEPTH) * POP_STAGGER_MILLIS

    fun pulseRowIndex(nonEmptyRowCount: Int, pulseOrdinal: Int): Int? {
        if (nonEmptyRowCount <= 0 || pulseOrdinal < 0) return null
        return pulseOrdinal % nonEmptyRowCount
    }

    /** Returns occupied cells reachable from the ceiling without traversing gaps. */
    fun <T : Any> connectedFrom(
        roots: Iterable<T>,
        neighbors: (T) -> Iterable<T>,
        isOccupied: (T) -> Boolean
    ): Set<T> {
        val reached = HashSet<T>()
        val pending = ArrayDeque<T>()
        for (root in roots) {
            if (isOccupied(root) && reached.add(root)) pending.addLast(root)
        }
        while (pending.isNotEmpty()) {
            for (neighbor in neighbors(pending.removeFirst())) {
                if (isOccupied(neighbor) && reached.add(neighbor)) pending.addLast(neighbor)
            }
        }
        return reached
    }

    /** Returns the hit group and adjacent matching groups in deterministic BFS order. */
    fun <T : Any, C : Any> colorChainGroups(
        root: T,
        neighbors: (T) -> Iterable<T>,
        colorOf: (T) -> C,
        isMatchColor: (C) -> Boolean,
        minimumGroupSize: Int = 3
    ): List<List<Pair<T, Int>>> {
        fun component(start: T): List<Pair<T, Int>> {
            val color = colorOf(start)
            if (!isMatchColor(color)) return emptyList()
            val distances = LinkedHashMap<T, Int>()
            val pending = ArrayDeque<T>()
            distances[start] = 0
            pending.addLast(start)
            while (pending.isNotEmpty()) {
                val current = pending.removeFirst()
                val nextDepth = distances.getValue(current) + 1
                for (neighbor in neighbors(current)) {
                    if (neighbor !in distances && colorOf(neighbor) == color && isMatchColor(colorOf(neighbor))) {
                        distances[neighbor] = nextDepth
                        pending.addLast(neighbor)
                    }
                }
            }
            return distances.entries.map { it.key to it.value }
        }

        val first = component(root)
        if (first.size < minimumGroupSize) return listOf(first)

        val groups = mutableListOf(first)
        val inspected = first.mapTo(HashSet()) { it.first }
        val frontier = ArrayDeque<T>()
        first.forEach { (cell, _) -> neighbors(cell).forEach(frontier::addLast) }
        while (frontier.isNotEmpty()) {
            val candidate = frontier.removeFirst()
            if (candidate in inspected || !isMatchColor(colorOf(candidate))) continue
            val adjacentGroup = component(candidate)
            inspected.addAll(adjacentGroup.map { it.first })
            if (adjacentGroup.size >= minimumGroupSize) {
                groups.add(adjacentGroup)
                adjacentGroup.forEach { (cell, _) -> neighbors(cell).forEach(frontier::addLast) }
            }
        }
        return groups
    }

    /** Returns a component and shortest grid distance from its root. */
    fun <T : Any> connectedDepths(
        root: T,
        neighbors: (T) -> Iterable<T>,
        canTraverse: (T) -> Boolean,
        maxDepth: Int = Int.MAX_VALUE
    ): List<Pair<T, Int>> {
        if (maxDepth < 0 || !canTraverse(root)) return emptyList()
        val depths = LinkedHashMap<T, Int>()
        val pending = ArrayDeque<T>()
        depths[root] = 0
        pending.addLast(root)
        while (pending.isNotEmpty()) {
            val current = pending.removeFirst()
            val depth = depths.getValue(current)
            if (depth >= maxDepth) continue
            for (next in neighbors(current)) {
                if (next !in depths && canTraverse(next)) {
                    depths[next] = depth + 1
                    pending.addLast(next)
                }
            }
        }
        return depths.map { (node, depth) -> node to depth }
    }

    fun <T : Any> nearestAvailable(
        candidates: Iterable<T>,
        x: Float,
        y: Float,
        isAvailable: (T) -> Boolean,
        center: (T) -> Pair<Float, Float>
    ): T? = candidates.asSequence().filter(isAvailable).minByOrNull { cell ->
        val (cellX, cellY) = center(cell)
        val dx = cellX - x
        val dy = cellY - y
        dx * dx + dy * dy
    }
}
