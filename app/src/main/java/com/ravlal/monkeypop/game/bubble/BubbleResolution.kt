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

    /** Picks the next rotatable gate slot, skipping permanently destroyed or player-occupied cells. */
    fun nextGateOpenIndex(
        gateSize: Int,
        currentOpenIndex: Int,
        canToggle: (Int) -> Boolean
    ): Int? {
        if (gateSize <= 0) return null
        return (1..gateSize)
            .map { step -> ((currentOpenIndex + step) % gateSize + gateSize) % gateSize }
            .firstOrNull(canToggle)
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

    /**
     * Guaranteed fallback slot picker when a shot hits a packed cluster edge/corner bubble
     * whose direct neighbors are all occupied. Prefers visible open cells adjacent to an
     * occupied bubble, then any open occupied-adjacent cell, then any open cell on the board.
     */
    fun <T : Any> nearestAttachableFallback(
        allCells: Iterable<T>,
        x: Float,
        y: Float,
        isAvailable: (T) -> Boolean,
        isVisible: (T) -> Boolean,
        hasOccupiedNeighbor: (T) -> Boolean,
        center: (T) -> Pair<Float, Float>
    ): T? {
        val available = allCells.filter(isAvailable)
        if (available.isEmpty()) return null
        return nearestAvailable(
            available.filter { isVisible(it) && hasOccupiedNeighbor(it) },
            x, y, { true }, center
        ) ?: nearestAvailable(
            available.filter(hasOccupiedNeighbor),
            x, y, { true }, center
        ) ?: nearestAvailable(
            available.filter(isVisible),
            x, y, { true }, center
        ) ?: nearestAvailable(available, x, y, { true }, center)
    }

    /**
     * When a matching shot hits a packed cluster bubble with no open direct neighbor,
     * finds the nearest open cell adjacent to the hit bubble's local same-color cluster
     * (within [maxDepth] hops) so the shot attaches to (and pops) the aimed cluster
     * instead of warping onto a closer unrelated bubble below.
     */
    fun <T : Any, C : Any> matchingClusterAttachTarget(
        hit: T,
        shotColor: C,
        neighbors: (T) -> Iterable<T>,
        colorOf: (T) -> C,
        x: Float,
        y: Float,
        isAvailable: (T) -> Boolean,
        isVisible: (T) -> Boolean,
        center: (T) -> Pair<Float, Float>,
        maxDepth: Int = 3
    ): T? {
        if (colorOf(hit) != shotColor) return null
        val cluster = connectedDepths(
            root = hit,
            neighbors = neighbors,
            canTraverse = { colorOf(it) == shotColor },
            maxDepth = maxDepth
        ).map { it.first }
        if (cluster.isEmpty()) return null
        val adjacentOpen = cluster.asSequence()
            .flatMap { neighbors(it).asSequence() }
            .filter(isAvailable)
            .distinct()
            .toList()
        if (adjacentOpen.isEmpty()) return null
        return nearestAvailable(
            adjacentOpen.filter(isVisible),
            x, y, { true }, center
        ) ?: nearestAvailable(adjacentOpen, x, y, { true }, center)
    }

    /**
     * Returns true when a matching shot hits a bubble whose same-color cluster is completely
     * walled off (no open slot returned by [matchingClusterAttachTarget]) yet already contains
     * at least 2 bubbles so the shot completes a 3+ match on impact instead of dropping onto an
     * unrelated neighbor below (e.g. a sealed top-corner group).
     */
    fun <T : Any, C : Any> canPopSealedMatch(
        hit: T,
        shotColor: C,
        neighbors: (T) -> Iterable<T>,
        colorOf: (T) -> C,
        isMatchColor: (C) -> Boolean
    ): Boolean {
        if (!isMatchColor(shotColor) || colorOf(hit) != shotColor) return false
        return connectedDepths(
            root = hit,
            neighbors = neighbors,
            canTraverse = { colorOf(it) == shotColor }
        ).size >= 2
    }

    /**
     * When a matching shot slips past an occupied top-left or top-right corner bubble through
     * the side wall margin and hits the ceiling, returns that nearby corner bubble so the shot
     * pops the corner match instead of dropping to a non-matching cell below (e.g. (2,10) under
     * green when (1,10) is occupied next to (0,10) orange).
     */
    fun <T : Any, C : Any> ceilingCornerSealedMatch(
        cornerCandidates: Iterable<T>,
        shotColor: C,
        x: Float,
        y: Float,
        maxDistance: Float,
        neighbors: (T) -> Iterable<T>,
        colorOf: (T) -> C,
        isMatchColor: (C) -> Boolean,
        center: (T) -> Pair<Float, Float>
    ): T? {
        if (!isMatchColor(shotColor)) return null
        val maxDistSq = maxDistance * maxDistance
        return cornerCandidates.asSequence()
            .filter { colorOf(it) == shotColor }
            .filter {
                val (cx, cy) = center(it)
                val dx = cx - x
                val dy = cy - y
                dx * dx + dy * dy <= maxDistSq
            }
            .filter { canPopSealedMatch(it, shotColor, neighbors, colorOf, isMatchColor) }
            .minByOrNull {
                val (cx, cy) = center(it)
                val dx = cx - x
                val dy = cy - y
                dx * dx + dy * dy
            }
    }

    /**
     * Picks the best open cell when a shot reaches the ceiling. Uses [primaryCandidates] first
     * when the closest candidate is within [maxPrimaryDistance]; otherwise compares against
     * visible occupied-adjacent open cells so top-edge corner shots never teleport across the
     * board to an unrelated open slot on the opposite side.
     */
    fun <T : Any> ceilingAttachTarget(
        primaryCandidates: Iterable<T>,
        allCells: Iterable<T>,
        x: Float,
        y: Float,
        isAvailable: (T) -> Boolean,
        isVisible: (T) -> Boolean,
        hasOccupiedNeighbor: (T) -> Boolean,
        center: (T) -> Pair<Float, Float>,
        maxPrimaryDistance: Float = Float.POSITIVE_INFINITY
    ): T? {
        val primary = nearestAvailable(primaryCandidates, x, y, isAvailable, center)
        if (primary != null) {
            val (px, py) = center(primary)
            val dx = px - x
            val dy = py - y
            if (dx * dx + dy * dy <= maxPrimaryDistance * maxPrimaryDistance) {
                return primary
            }
        }
        val fallback = nearestAttachableFallback(
            allCells = allCells,
            x = x,
            y = y,
            isAvailable = isAvailable,
            isVisible = isVisible,
            hasOccupiedNeighbor = hasOccupiedNeighbor,
            center = center
        )
        if (primary == null) return fallback
        if (fallback == null) return primary
        val (px, py) = center(primary)
        val (fx, fy) = center(fallback)
        val primaryDistSq = (px - x) * (px - x) + (py - y) * (py - y)
        val fallbackDistSq = (fx - x) * (fx - x) + (fy - y) * (fy - y)
        return if (fallbackDistSq <= primaryDistSq) fallback else primary
    }
}
