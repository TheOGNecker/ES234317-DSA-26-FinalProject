/**
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2026/2027
 * Group Capstone Project
 * Group #1
 * 1 - 5026251067 - Ezra Gavrila Simangunsong (TheOGNecker)
 * 2 - 5026251099 - Raditya Ananda Abe (radityand)
 */

package maze;

import java.util.ArrayList;
import java.util.List;

public final class Maze {
    private final List<String> rows;
    private final Cell start;
    private final Cell exit;

    public Maze(String... lines) {
        rows = List.of(lines);
        if (rows.isEmpty() || rows.get(0).isEmpty()) {
            throw new IllegalArgumentException("Supply a non-empty map.");
        }
        Cell s = null;
        Cell e = null;
        for (int r = 0; r < height(); r++) {
            String line = rows.get(r);
            if (line.length() != width() || !line.matches("[.#SE]+")) {
                throw new IllegalArgumentException("Check row widths and map symbols.");
            }
            for (int c = 0; c < width(); c++) {
                char symbol = line.charAt(c);
                if (symbol == 'S') {
                    if (s != null) throw new IllegalArgumentException("Multiple starts.");
                    s = new Cell(r, c);
                }
                if (symbol == 'E') {
                    if (e != null) throw new IllegalArgumentException("Multiple exits.");
                    e = new Cell(r, c);
                }
            }
        }
        if (s == null || e == null) throw new IllegalArgumentException("Require S and E.");
        start = s;
        exit = e;
    }

    public int height() { return rows.size(); }
    public int width() { return rows.get(0).length(); }
    public Cell start() { return start; }
    public Cell exit() { return exit; }

    public boolean open(Cell p) {
        return p.row() >= 0 && p.row() < height() && p.col() >= 0 && p.col() < width()
                && rows.get(p.row()).charAt(p.col()) != '#';
    }

    /** Legal destinations one move from an open cell. */
    public List<Cell> neighbours(Cell p) {
        if (!open(p)) return List.of();

        List<Cell> result = new ArrayList<>();
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] direction : directions) {
            Cell candidate = p.offset(direction[0], direction[1]);
            if (open(candidate)) result.add(candidate);
        }
        return List.copyOf(result);
    }
}
