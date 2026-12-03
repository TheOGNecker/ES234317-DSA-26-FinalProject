package maze;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.Border;

public final class MazeApp extends JPanel {
    static final Maze DEMO = new Maze("S..#...", ".#.#.#.", "...#.#.", ".#...#E", ".......");
    private static final int TILE_SIZE = 64;
    private static final Color FLOOR_COLOR = new Color(28, 28, 32);
    private static final int PLAYER_IMAGE_2_HEIGHT = 370;
    private static final int PLAYER_OVERLAP = 43;
    // Image 2 offsets are measured in pixels at the standard tile size; adjust by +/-1 to tune.
    private static final int PLAYER_IMAGE_2_REST_X_OFFSET = 0;
    private static final int PLAYER_IMAGE_2_REST_Y_OFFSET = 3;
    private static final int PLAYER_IMAGE_2_BREATH_Y_OFFSET = -1;
    private static final int PLAYER_IMAGE_3_X = 343;
    private static final int PLAYER_IMAGE_3_Y = 363;
    private final GameState game;
    private final MazeTile[][] tiles;
    private final JLabel message = new JLabel();
    private final BufferedImage wallImage;
    private final BufferedImage bottomWallImage;
    private final BufferedImage startImage;
    private final BufferedImage exitImage;
    private final BufferedImage floorImage;
    private final BufferedImage frameImage;
    private final BufferedImage playerTopImage;
    private final BufferedImage playerBottomImage;
    private final BufferedImage playerHiltImage;
    private final SoundPlayer caveDrips = new SoundPlayer("cave-drips.wav");
    private final SoundPlayer dungeonAmbience = new SoundPlayer("dungeon-ambience.wav");
    private final SoundPlayer footstep = new SoundPlayer("footstep.wav");
    private final SoundPlayer frameHit = new SoundPlayer("frame-hit.wav");
    private final SoundPlayer wallHit = new SoundPlayer("wall-hit.wav");
    private final SoundPlayer gateOpen = new SoundPlayer("gate-open.wav");
    private final SoundPlayer gateClosed = new SoundPlayer("gate-closed.wav");
    private final Timer breathingTimer;
    private boolean breathingUp;
    private Cell hint;

    public MazeApp(GameState game) {
        super(new BorderLayout(8, 0));
        this.game = game;
        wallImage = loadImage("2d-block-grey.jpg");
        bottomWallImage = loadImage("2d-block-grey-bottom.jpg");
        startImage = loadImage("gate-1-front.png");
        exitImage = loadImage("gate-2-front.png");
        floorImage = loadImage("2d-floor.jpg");
        frameImage = loadImage("frame-thin.jpg");
        playerTopImage = loadImage("player_standing_top.png");
        playerBottomImage = loadImage("player_standing_bottom.png");
        playerHiltImage = loadImage("player_standing_top_hilt.png");
        caveDrips.setVolume(-10f);
        dungeonAmbience.setVolume(-35f);
        setBackground(FLOOR_COLOR);
        setBorder(new ImageFrameBorder(frameImage));
        Maze maze = game.maze();
        tiles = new MazeTile[maze.height()][maze.width()];
        JPanel grid = new JPanel(new GridLayout(maze.height(), maze.width(), 0, 0));
        grid.setBackground(FLOOR_COLOR);
        for (int r = 0; r < maze.height(); r++) {
            for (int c = 0; c < maze.width(); c++) {
                MazeTile tile = new MazeTile(floorImage);
                tile.setPreferredSize(new Dimension(TILE_SIZE, TILE_SIZE));
                tiles[r][c] = tile;
                grid.add(tile);
            }
        }
        JPanel bar = imageBackgroundPanel(loadImage("2d-top-wall.jpg"), new FlowLayout());
        direction(bar, "Up", "UP", "up.png", -1, 0);
        direction(bar, "Down", "DOWN", "down.png", 1, 0);
        direction(bar, "Left", "LEFT", "left.png", 0, -1);
        direction(bar, "Right", "RIGHT", "right.png", 0, 1);
        JButton ask = textureButton("Hint", "hint.png", 96, 30);
        ask.addActionListener(e -> showHint());
        bar.add(ask);
        JButton reset = textureButton("Restart", "restart.png", 96, 30);
        reset.addActionListener(e -> {
            game.reset();
            hint = null;
            gateOpen.play();
            draw("Restarted.");
        });
        bar.add(reset);
        JPanel footer = imageBackgroundPanel(floorImage, new BorderLayout());
        footer.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        message.setForeground(Color.WHITE);
        footer.add(message, BorderLayout.CENTER);
        add(grid, BorderLayout.CENTER);
        add(bar, BorderLayout.NORTH);
        add(footer, BorderLayout.SOUTH);
        breathingTimer = new Timer(450, event -> {
            breathingUp = !breathingUp;
            Cell player = game.player();
            tiles[player.row()][player.col()].setBreathingUp(breathingUp);
        });
        breathingTimer.setCoalesce(true);
        draw("Guide P to E. Use the arrow keys or buttons.");
    }

    @Override
    public void addNotify() {
        super.addNotify();
        caveDrips.loop();
        dungeonAmbience.loop();
        gateOpen.play();
        breathingTimer.start();
    }

    @Override
    public void removeNotify() {
        breathingTimer.stop();
        caveDrips.stop();
        dungeonAmbience.stop();
        super.removeNotify();
    }

    private static BufferedImage loadImage(String filename) {
        Path path = Path.of("assets", "images", filename);
        try {
            BufferedImage image = ImageIO.read(path.toFile());
            if (image == null) {
                throw new IllegalStateException("Unsupported or invalid image: " + path);
            }
            return image;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load image: " + path, exception);
        }
    }

    private static JPanel imageBackgroundPanel(BufferedImage image, LayoutManager layout) {
        return new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                if (getHeight() == 0) return;
                int tileWidth = Math.max(1,
                        image.getWidth() * getHeight() / image.getHeight());
                for (int x = 0; x < getWidth(); x += tileWidth) {
                    graphics.drawImage(image, x, 0, tileWidth, getHeight(), null);
                }
            }
        };
    }

    private final class MazeTile extends JLabel {
        private final BufferedImage floorImage;
        private BufferedImage cellImage;
        private boolean floor;
        private boolean stretchCellImage;
        private boolean player;
        private boolean hint;
        private boolean breathingUp;

        MazeTile(BufferedImage floorImage) {
            this.floorImage = floorImage;
            setOpaque(false);
        }

        void setScene(boolean floor, BufferedImage cellImage, boolean stretchCellImage,
                boolean player, boolean hint, boolean breathingUp) {
            this.floor = floor;
            this.cellImage = cellImage;
            this.stretchCellImage = stretchCellImage;
            this.player = player;
            this.hint = hint;
            this.breathingUp = breathingUp;
            repaint();
        }

        void setBreathingUp(boolean breathingUp) {
            this.breathingUp = breathingUp;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setColor(FLOOR_COLOR);
            g.fillRect(0, 0, getWidth(), getHeight());
            if (floor) {
                TexturePaint texture = new TexturePaint(floorImage, new Rectangle2D.Double(
                        -getX(), -getY(), floorImage.getWidth(), floorImage.getHeight()));
                g.setPaint(texture);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
            if (cellImage != null) {
                drawImage(g, cellImage, stretchCellImage);
            }
            if (player) {
                drawPlayer(g);
            }
            if (hint) {
                g.setColor(Color.YELLOW);
                g.setFont(getFont().deriveFont(Font.BOLD,
                        Math.max(18f, Math.min(42f, getHeight() / 2f))));
                FontMetrics metrics = g.getFontMetrics();
                String mark = "!";
                g.drawString(mark, (getWidth() - metrics.stringWidth(mark)) / 2,
                        (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            }
            g.dispose();
        }

        private void drawImage(Graphics2D graphics, BufferedImage image, boolean stretch) {
            int width = getWidth();
            int height = getHeight();
            if (!stretch) {
                double scale = Math.min((double) width / image.getWidth(),
                        (double) height / image.getHeight());
                width = Math.max(1, (int) Math.round(image.getWidth() * scale));
                height = Math.max(1, (int) Math.round(image.getHeight() * scale));
            }
            int x = (getWidth() - width) / 2;
            int y = (getHeight() - height) / 2;
            graphics.drawImage(image, x, y, width, height, null);
        }

        private void drawPlayer(Graphics2D graphics) {
            int spriteWidth = playerBottomImage.getWidth();
            int spriteHeight = PLAYER_IMAGE_2_HEIGHT + playerBottomImage.getHeight()
                    - PLAYER_OVERLAP;
            double scale = Math.min((double) getWidth() / spriteWidth,
                    (double) getHeight() / spriteHeight);
            int width = Math.max(1, (int) Math.round(spriteWidth * scale));
            int bottomHeight = Math.max(1, (int) Math.round(playerBottomImage.getHeight() * scale));
            int topHeight = Math.max(1, (int) Math.round(PLAYER_IMAGE_2_HEIGHT * scale));
            double topScale = (double) topHeight / playerTopImage.getHeight();
            int topWidth = Math.max(1, (int) Math.round(playerTopImage.getWidth() * topScale));
            int x = (getWidth() - width) / 2;
            int y = (getHeight() - (int) Math.round(spriteHeight * scale)) / 2;
            int bottomY = y + (int) Math.round(
                    (PLAYER_IMAGE_2_HEIGHT - PLAYER_OVERLAP) * scale);
            int topX = x + (width - topWidth) / 2
                    + scaledPlayerOffset(PLAYER_IMAGE_2_REST_X_OFFSET, scale, spriteHeight);
            int topY = y + scaledPlayerOffset(PLAYER_IMAGE_2_REST_Y_OFFSET, scale, spriteHeight);
            if (breathingUp) {
                topY += scaledPlayerOffset(PLAYER_IMAGE_2_BREATH_Y_OFFSET, scale, spriteHeight);
            }
            int hiltWidth = Math.max(1, (int) Math.round(playerHiltImage.getWidth()
                    * topScale * scale));
            int hiltHeight = Math.max(1, (int) Math.round(playerHiltImage.getHeight()
                    * topScale * scale));
            int hiltX = x + (int) Math.round(PLAYER_IMAGE_3_X * scale);
            int hiltY = y + (int) Math.round(PLAYER_IMAGE_3_Y * scale);

            graphics.drawImage(playerBottomImage, x, bottomY, width, bottomHeight, null);
            graphics.drawImage(playerTopImage, topX, topY, topWidth, topHeight, null);
            graphics.drawImage(playerHiltImage, hiltX, hiltY, hiltWidth, hiltHeight, null);
        }

        private int scaledPlayerOffset(int offset, double scale, int spriteHeight) {
            return (int) Math.round(offset * scale * spriteHeight / TILE_SIZE);
        }

    }

    private static final class ImageFrameBorder implements Border {
        private static final int THICKNESS = 42;
        private static final int OUTER = 32;
        private static final int INNER_LEFT = 245;
        private static final int INNER_TOP = 246;
        private static final int INNER_RIGHT = 1802;
        private static final int INNER_BOTTOM = 1806;
        private static final int SOURCE_END = 2016;
        private final BufferedImage image;

        ImageFrameBorder(BufferedImage image) {
            this.image = image;
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(THICKNESS, THICKNESS, THICKNESS, THICKNESS);
        }

        @Override
        public boolean isBorderOpaque() {
            return false;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y,
                int width, int height) {
            int right = x + width;
            int bottom = y + height;
            int t = THICKNESS;

            drawSlice(graphics, x, y, x + t, y + t,
                    OUTER, OUTER, INNER_LEFT, INNER_TOP);
            drawSlice(graphics, right - t, y, right, y + t,
                    INNER_RIGHT, OUTER, SOURCE_END, INNER_TOP);
            drawSlice(graphics, x, bottom - t, x + t, bottom,
                    OUTER, INNER_BOTTOM, INNER_LEFT, SOURCE_END);
            drawSlice(graphics, right - t, bottom - t, right, bottom,
                    INNER_RIGHT, INNER_BOTTOM, SOURCE_END, SOURCE_END);

            drawSlice(graphics, x + t, y, right - t, y + t,
                    INNER_LEFT, OUTER, INNER_RIGHT, INNER_TOP);
            drawSlice(graphics, x + t, bottom - t, right - t, bottom,
                    INNER_LEFT, INNER_BOTTOM, INNER_RIGHT, SOURCE_END);
            drawSlice(graphics, x, y + t, x + t, bottom - t,
                    OUTER, INNER_TOP, INNER_LEFT, INNER_BOTTOM);
            drawSlice(graphics, right - t, y + t, right, bottom - t,
                    INNER_RIGHT, INNER_TOP, SOURCE_END, INNER_BOTTOM);
        }

        private void drawSlice(Graphics graphics, int dx1, int dy1, int dx2, int dy2,
                int sx1, int sy1, int sx2, int sy2) {
            graphics.drawImage(image, dx1, dy1, dx2, dy2, sx1, sy1, sx2, sy2, null);
        }
    }

    private JButton textureButton(String label, String image, int width, int height) {
        ImageIcon icon = new ImageIcon(
                loadImage(image).getScaledInstance(width, height, Image.SCALE_FAST));
        JButton button = new JButton(icon);
        button.setPreferredSize(new Dimension(width, height));
        button.setToolTipText(label);
        button.getAccessibleContext().setAccessibleName(label);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        return button;
    }

    private void direction(JPanel bar, String label, String key, String image, int dr, int dc) {
        Action action = new AbstractAction(label) {
            public void actionPerformed(ActionEvent event) {
                if (game.won()) { draw("Exit reached. Restart to play again."); return; }
                boolean moved = game.move(dr, dc);
                if (moved) {
                    hint = null;
                    if (game.won()) {
                        gateClosed.play();
                    } else {
                        footstep.play(250);
                    }
                } else {
                    Cell destination = game.player().offset(dr, dc);
                    if (destination.row() < 0 || destination.row() >= game.maze().height()
                            || destination.col() < 0 || destination.col() >= game.maze().width()) {
                        frameHit.play();
                    } else if (!game.maze().open(destination)) {
                        wallHit.play();
                    }
                }
                draw(game.won() ? "Exit reached!" : moved ? "Keep exploring." : "No move.");
            }
        };
        JButton button = textureButton(label, image, 40, 40);
        button.addActionListener(action);
        bar.add(button);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, action);
    }

    private void showHint() {
        if (game.won()) { draw("Already at the exit."); return; }
        try {
            List<Cell> route = game.route();
            hint = route.size() > 1 ? route.get(1) : null;
            draw(hint == null ? "No route to the exit." : "Try the tile marked +.");
        } catch (UnsupportedOperationException unfinished) {
            draw(unfinished.getMessage());
        }
    }

    private void draw(String feedback) {
        Maze maze = game.maze();
        for (int r = 0; r < tiles.length; r++) {
            for (int c = 0; c < tiles[r].length; c++) {
                Cell p = new Cell(r, c);
                MazeTile tile = tiles[r][c];
                BufferedImage cellImage = null;
                boolean stretchImage = false;
                if (p.equals(game.player())) {
                    cellImage = p.equals(maze.start()) ? startImage
                            : p.equals(maze.exit()) ? exitImage : null;
                } else if (!p.equals(hint)) {
                    if (p.equals(maze.exit())) {
                        cellImage = exitImage;
                    } else if (p.equals(maze.start())) {
                        cellImage = startImage;
                    } else if (!maze.open(p)) {
                        boolean exposedBottom = r == tiles.length - 1
                                || maze.open(new Cell(r + 1, c));
                        cellImage = exposedBottom ? bottomWallImage : wallImage;
                        stretchImage = true;
                    }
                }
                tile.setScene(maze.open(p), cellImage, stretchImage,
                        p.equals(game.player()), p.equals(hint), breathingUp);
            }
        }
        message.setText("Moves " + game.moves() + "   |   " + feedback);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Maze Escape | ES234317");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(new MazeApp(new GameState(DEMO, new BfsFinder())));
            frame.pack();
            frame.setLocationByPlatform(true);
            frame.setVisible(true);
        });
    }
}
