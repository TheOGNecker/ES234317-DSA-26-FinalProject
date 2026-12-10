/**
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2026/2027
 * Group Capstone Project
 * Group #1
 * 1 - 5026251067 - Ezra Gavrila Simangunsong (TheOGNecker)
 * 2 - 5026251099 - Raditya Ananda Abe (radityand)
 */

package maze;

import java.util.List;

public interface PathFinder {
    /** Both endpoints are open. Include both endpoints; empty means unreachable. */
    List<Cell> path(Maze maze, Cell from, Cell to);
}
