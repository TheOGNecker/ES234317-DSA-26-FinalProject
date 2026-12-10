/**
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2026/2027
 * Group Capstone Project
 * Group #1
 * 1 - 5026251067 - Ezra Gavrila Simangunsong (TheOGNecker)
 * 2 - 5026251099 - Raditya Ananda Abe (radityand)
 */

package maze;

/** Zero-based coordinates. Records provide value equality for sets and maps. */
public record Cell(int row, int col) {
    public Cell offset(int dr, int dc) { return new Cell(row + dr, col + dc); }
}
