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

public final class Checks {
    private static void require(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }

    private static void checkRoute(Maze maze, List<Cell> route, Cell from, Cell to,
            int expectedMoves, String label) {
        require(route.size() == expectedMoves + 1, label + ": move count");
        require(route.get(0).equals(from) && route.get(route.size() - 1).equals(to),
                label + ": endpoints");
        for (int i = 1; i < route.size(); i++) {
            require(maze.neighbours(route.get(i - 1)).contains(route.get(i)),
                    label + ": adjacent steps");
        }
    }

    private static void checkMapAndDetour() {
        Maze maze = new Maze("S#E", "...");
        GameState game = new GameState(maze, new BfsFinder());
        require(!maze.open(new Cell(0, 1)), "wall");
        require(!maze.open(new Cell(-1, 0)), "boundary");
        require(maze.open(maze.exit()), "exit is walkable");
        require(game.moves() == 0 && game.player().equals(maze.start()), "initial state");
        require(maze.neighbours(new Cell(0, 1)).isEmpty(),
                "blocked origin has no neighbours");
        require(maze.neighbours(new Cell(-1, 0)).isEmpty(),
                "out-of-bounds origin has no neighbours");
        require(maze.neighbours(maze.start()).equals(List.of(new Cell(1, 0))),
                "start neighbours");
        Maze junction = new Maze("...", ".S.", "..E");
        require(junction.neighbours(new Cell(1, 1)).equals(List.of(new Cell(0, 1),
                new Cell(2, 1), new Cell(1, 0), new Cell(1, 2))),
                "junction neighbours use up, down, left, right order");
        for (int row = 0; row < maze.height(); row++) {
            for (int col = 0; col < maze.width(); col++) {
                Cell cell = new Cell(row, col);
                for (Cell neighbour : maze.neighbours(cell)) {
                    require(maze.neighbours(neighbour).contains(cell), "edges are undirected");
                }
            }
        }
        require(!game.move(0, 1) && game.moves() == 0, "wall leaves state unchanged");

        List<Cell> route = game.route();
        checkRoute(maze, route, maze.start(), maze.exit(), 4, "four-move detour");
        require(route.get(1).equals(new Cell(1, 0)), "hint from start points down");
        List<Cell> repeatedRoute = game.route();
        require(route.equals(repeatedRoute), "repeated route is stable");
        require(game.player().equals(maze.start()) && game.moves() == 0,
                "route preserves game state");

        require(game.move(1, 0) && game.move(0, 1), "move to junction");
        route = game.route();
        checkRoute(maze, route, new Cell(1, 1), maze.exit(), 2, "route from junction");
        require(route.get(1).equals(new Cell(1, 2)), "hint from junction points right");
        require(game.moves() == 2 && game.player().equals(new Cell(1, 1)),
                "hint preserves current state");
    }

    private static void checkCycleAndEqualEndpoints() {
        Maze maze = new Maze("S.", ".E");
        List<Cell> route = new BfsFinder().path(maze, maze.start(), maze.exit());
        checkRoute(maze, route, maze.start(), maze.exit(), 2, "cyclic maze");
        require(maze.neighbours(maze.start()).contains(route.get(1)),
                "first step in cyclic maze is legal");
        require(route.get(1).equals(new Cell(1, 0)), "down-first shortest-path tie break");

        List<Cell> sameCellRoute = new BfsFinder().path(maze, maze.start(), maze.start());
        require(sameCellRoute.equals(List.of(maze.start())), "equal endpoints");
    }

    private static void checkUnreachableExit() {
        Maze maze = new Maze("S#E");
        GameState game = new GameState(maze, new BfsFinder());
        require(game.route().isEmpty(), "unreachable exit has empty route");
    }

    private static void checkWinAndRestart() {
        GameState game = new GameState(new Maze("SE"), new BfsFinder());
        Cell start = game.player();
        require(!game.move(0, -1) && !game.move(1, 1), "invalid moves are rejected");
        require(game.player().equals(start) && game.moves() == 0, "invalid moves preserve state");
        require(game.move(0, 1) && game.won() && game.moves() == 1, "right move wins");
        require(!game.move(0, -1) && game.player().equals(game.maze().exit())
                && game.moves() == 1, "moves after victory are ignored");
        game.reset();
        require(game.player().equals(start) && game.moves() == 0 && !game.won(),
                "restart restores initial state");
    }

    private static void checkLevels() {
        checkLevel("easy", MazeApp.EASY, 7, 5);
        checkLevel("medium", MazeApp.MEDIUM, 12, 10);
        checkLevel("hard", MazeApp.HARD, 15, 12);
    }

    private static void checkLevel(String name, Maze maze, int width, int height) {
        require(maze.width() == width && maze.height() == height, name + " dimensions");
        List<Cell> route = new BfsFinder().path(maze, maze.start(), maze.exit());
        require(!route.isEmpty(), name + " exit is reachable");
        checkRoute(maze, route, maze.start(), maze.exit(), route.size() - 1, name + " route");
    }

    public static void main(String[] args) {
        checkLevels();
        checkMapAndDetour();
        checkCycleAndEqualEndpoints();
        checkUnreachableExit();
        checkWinAndRestart();
        System.out.println("All model checks passed.");
    }
}
