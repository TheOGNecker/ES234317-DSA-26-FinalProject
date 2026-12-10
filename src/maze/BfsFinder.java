/**
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2026/2027
 * Group Capstone Project
 * Group #1
 * 1 - 5026251067 - Ezra Gavrila Simangunsong (TheOGNecker)
 * 2 - 5026251099 - Raditya Ananda Abe (radityand)
 */

package maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

public final class BfsFinder implements PathFinder {
    @Override
    // TODO C: FIFO frontier, discovery record, parents, then route reconstruction.
    public List<Cell> path(Maze maze, Cell from, Cell to) {
        //<CHANGES DONE>
        if (from.equals(to)) return List.of(from);

        Queue<Cell> frontier = new ArrayDeque<>();
        Map<Cell, Cell> parents = new HashMap<>();
        frontier.add(from);
        parents.put(from, null);

        while (!frontier.isEmpty()) {
            Cell current = frontier.remove();
            if (current.equals(to)) break;

            for (Cell neighbour : maze.neighbours(current)) {
                if (!parents.containsKey(neighbour)) {
                    parents.put(neighbour, current);
                    frontier.add(neighbour);
                }
            }
        }

        if (!parents.containsKey(to)) return List.of();

        List<Cell> route = new ArrayList<>();
        for (Cell cell = to; cell != null; cell = parents.get(cell)) {
            route.add(cell);
        }
        Collections.reverse(route);
        return List.copyOf(route);
        //</CHANGES DONE>
    }
}

