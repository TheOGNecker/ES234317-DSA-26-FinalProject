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
    static final Maze EASY = new Maze(
            "S.#....",
            "#.#.##.",
            "....#..",
            ".##.#.#",
            "..#...E");
    static final Maze MEDIUM = new Maze(
            "S..#....#...",
            "##.#.##.#.#.",
            ".....#....#.",
            ".#####.####.",
            ".#.....#....",
            ".#.#####.###",
            "...#.....#..",
            "##.#######.#",
            ".....#......",
            ".###...####E");
    static final Maze HARD = new Maze(
            "S...#.....#....",
            "###.#.###.#.##.",
            "....#.#......#.",
            ".####.#.####.#.",
            ".#....#....#...",
            ".#.#.#####.####",
            "...#.....#.....",
            "####.###.#####.",
            ".....#.......#.",
            ".######.#######",
            ".......#.....#.",
            "######...###..E");
    private static final int TILE_SIZE = 64;
    private static final Color FLOOR_COLOR = new Color(28, 28, 32);
    private static final int HINT_BUTTON_WIDTH = 64;
    private static final int LEVEL_BUTTON_WIDTH = 96;
    private static final int LEVEL_BUTTON_HEIGHT = 48;
    private static final double GATE_SIZE_RATIO = 0.78;
    private static final int STATUS_PANEL_HEIGHT = 76;
    private static final int STATUS_PANEL_BOTTOM_OVERLAP = 35;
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
    private JLayeredPane gameArea;
    private final JLabel movesLabel = new JLabel();
    private final JLabel message = new JLabel();
    private final BufferedImage wallImage;
    private final BufferedImage bottomWallImage;
    private final BufferedImage floorImage;
    private final BufferedImage startImage;
    private final BufferedImage exitImage;
    private final BufferedImage playerBottomImage;
    private final BufferedImage playerTopImage;
    private final BufferedImage playerHiltImage;
    private final SoundPlayer caveDrips;
    private final SoundPlayer dungeonAmbience;
    private final SoundPlayer footstep;
    private final SoundPlayer frameHit;
    private final SoundPlayer gateClosed;
    private final SoundPlayer gateOpen;
    private final SoundPlayer wallHit;
    private final Timer breathingTimer;
    private final HintIcon hintIcon;
    private final JButton hintButton;
    private final Timer hintIdleTimer;
    private final Timer hintPulseTimer;
    private Cell hint;
    private boolean breathingUp;

    public MazeApp(GameState game) {
        super(new BorderLayout(8, 0));
        this.game = game;

        wallImage = loadImage("2d-block-grey.jpg");
        bottomWallImage = loadImage("2d-block-grey-bottom.jpg");
        floorImage = loadImage("2d-floor.jpg");
        startImage = loadImage("gate-1-front.png");
        exitImage = loadImage("gate-2-front.png");
        playerBottomImage = loadImage("player_standing_bottom.png");
        playerTopImage = loadImage("player_standing_top.png");
        playerHiltImage = loadImage("player_standing_top_hilt.png");

        caveDrips = new SoundPlayer("cave-drips.wav");
        dungeonAmbience = new SoundPlayer("dungeon-ambience.wav");
        footstep = new SoundPlayer("footstep.wav");
        frameHit = new SoundPlayer("frame-hit.wav");
        gateClosed = new SoundPlayer("gate-closed.wav");
        gateOpen = new SoundPlayer("gate-open.wav");
        wallHit = new SoundPlayer("wall-hit.wav");

        setBorder(new ImageFrameBorder(loadImage("frame-thin.jpg")));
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

        JPanel toolbar = imageBackgroundPanel(loadImage("2d-top-wall.jpg"), new BorderLayout());
        JPanel levels = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        levels.setOpaque(false);
        levels.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 8));
        ButtonGroup levelButtons = new ButtonGroup();
        addLevelButton(levels, levelButtons, "demo", "Demo", DEMO);
        addLevelButton(levels, levelButtons, "easy", "Easy", EASY);
        addLevelButton(levels, levelButtons, "medium", "Medium", MEDIUM);
        addLevelButton(levels, levelButtons, "hard", "Hard", HARD);
        toolbar.add(levels, BorderLayout.WEST);

        JPanel bar = new JPanel(new FlowLayout());
        bar.setOpaque(false);
        direction(bar, "Up", "UP", "up.png", -1, 0);
        direction(bar, "Down", "DOWN", "down.png", 1, 0);
        direction(bar, "Left", "LEFT", "left.png", 0, -1);
        direction(bar, "Right", "RIGHT", "right.png", 0, 1);
        hintIcon = new HintIcon(loadImage("hint.png"), HINT_BUTTON_WIDTH, 40);
        hintButton = new JButton(hintIcon);
        hintButton.setPreferredSize(new Dimension(hintIcon.getIconWidth(), hintIcon.getIconHeight()));
        hintButton.setToolTipText("Hint");
        hintButton.getAccessibleContext().setAccessibleName("Hint");
        hintButton.setBorder(BorderFactory.createEmptyBorder());
        hintButton.setBorderPainted(false);
        hintButton.setContentAreaFilled(false);
        hintButton.setFocusPainted(false);
        hintButton.addActionListener(event -> showHint());
        bar.add(hintButton);
        JButton reset = textureButton("Restart", "restart.png", 96, 30);
        reset.addActionListener(event -> {
            game.reset();
            hint = null;
            resetHintIdleCue();
            gateOpen.play();
            draw("Restarted.");
        });
        bar.add(reset);
        toolbar.add(bar, BorderLayout.EAST);

        Font statusFont = new Font("Georgia", Font.BOLD, 16);
        movesLabel.setFont(statusFont);
        movesLabel.setHorizontalAlignment(SwingConstants.LEFT);
        movesLabel.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
        message.setFont(statusFont);
        message.setHorizontalAlignment(SwingConstants.RIGHT);
        message.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
        JPanel statusPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setColor(new Color(28, 24, 23, 230));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
            }
        };
        statusPanel.setOpaque(false);
        // These source bounds exclude the transparent padding in the wide frame image.
        statusPanel.setBorder(new ImageFrameBorder(loadImage("bottom_text_frame.png"),
                16, 5, 267, 40, 301, 1337, 467, 1372, 500));
        statusPanel.add(movesLabel, BorderLayout.WEST);
        statusPanel.add(message, BorderLayout.EAST);

        gameArea = new JLayeredPane() {
            @Override
            public void doLayout() {
                int boardHeight = Math.max(0, getHeight() - STATUS_PANEL_BOTTOM_OVERLAP);
                grid.setBounds(0, 0, getWidth(), boardHeight);
                int statusWidth = Math.max(1, Math.min(560, getWidth() - 16));
                int statusHeight = Math.min(STATUS_PANEL_HEIGHT, boardHeight);
                statusPanel.setBounds((getWidth() - statusWidth) / 2,
                        Math.max(0, boardHeight - statusHeight + STATUS_PANEL_BOTTOM_OVERLAP),
                        statusWidth, statusHeight);
            }

            @Override
            public Dimension getPreferredSize() {
                return grid.getPreferredSize();
            }
        };
        gameArea.add(grid, JLayeredPane.DEFAULT_LAYER);
        gameArea.add(statusPanel, JLayeredPane.PALETTE_LAYER);

        add(gameArea, BorderLayout.CENTER);
        add(toolbar, BorderLayout.NORTH);
        breathingTimer = new Timer(250, event -> {
            breathingUp = !breathingUp;
            drawTiles();
        });
        hintPulseTimer = new Timer(30, event -> {
            hintIcon.advancePulse();
            hintButton.repaint();
        });
        hintIdleTimer = new Timer(5000, event -> {
            hintIcon.setPulsing(true);
            hintPulseTimer.start();
            hintButton.repaint();
        });
        hintIdleTimer.setRepeats(false);
        draw("Guide P to E. Use the arrow keys or buttons.");
    }

    @Override
    public void doLayout() {
        super.doLayout();
        if (gameArea != null) {
            Rectangle bounds = gameArea.getBounds();
            bounds.height += STATUS_PANEL_BOTTOM_OVERLAP;
            gameArea.setBounds(bounds);
        }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        caveDrips.loop();
        dungeonAmbience.loop();
        gateOpen.play();
        breathingTimer.start();
        resetHintIdleCue();
    }

    @Override
    public void removeNotify() {
        breathingTimer.stop();
        hintIdleTimer.stop();
        hintPulseTimer.stop();
        hintIcon.setPulsing(false);
        caveDrips.stop();
        dungeonAmbience.stop();
        footstep.stop();
        frameHit.stop();
        gateClosed.stop();
        gateOpen.stop();
        wallHit.stop();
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

    private void addLevelButton(JPanel panel, ButtonGroup group, String imageName,
            String label, Maze level) {
        ImageIcon offIcon = new ImageIcon(loadImage(imageName + "-off.png")
                .getScaledInstance(LEVEL_BUTTON_WIDTH, LEVEL_BUTTON_HEIGHT, Image.SCALE_FAST));
        ImageIcon onIcon = new ImageIcon(loadImage(imageName + "-on.png")
                .getScaledInstance(LEVEL_BUTTON_WIDTH, LEVEL_BUTTON_HEIGHT, Image.SCALE_FAST));
        JToggleButton button = new JToggleButton(offIcon);
        button.setSelectedIcon(onIcon);
        button.setPreferredSize(new Dimension(LEVEL_BUTTON_WIDTH, LEVEL_BUTTON_HEIGHT));
        button.setToolTipText(label);
        button.getAccessibleContext().setAccessibleName(label);
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        group.add(button);
        button.setSelected(game.maze() == level);
        button.addActionListener(event -> selectLevel(level));
        panel.add(button);
    }

    private void selectLevel(Maze level) {
        if (game.maze() == level) return;
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window instanceof JFrame frame) {
            frame.setContentPane(new MazeApp(new GameState(level, new BfsFinder())));
            frame.pack();
            frame.setLocationRelativeTo(null);
        }
    }

    private JPanel imageBackgroundPanel(BufferedImage image, LayoutManager layout) {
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

    private void resetHintIdleCue() {
        hintIdleTimer.stop();
        hintPulseTimer.stop();
        hintIcon.setPulsing(false);
        hintIcon.resetPulse();
        hintButton.repaint();
        if (isDisplayable() && !game.won()) {
            hintIdleTimer.start();
        }
    }

    private static final class HintIcon implements Icon {
        private final BufferedImage image;
        private final int imageWidth;
        private final int imageHeight;
        private double pulsePhase;
        private boolean pulsing;

        HintIcon(BufferedImage image, int imageWidth, int imageHeight) {
            this.image = image;
            this.imageWidth = imageWidth;
            this.imageHeight = imageHeight;
        }

        @Override
        public int getIconWidth() {
            return imageWidth + 8;
        }

        @Override
        public int getIconHeight() {
            return imageHeight + 8;
        }

        void setPulsing(boolean pulsing) {
            this.pulsing = pulsing;
        }

        void advancePulse() {
            pulsePhase = (pulsePhase + 0.12) % (Math.PI * 2);
        }

        void resetPulse() {
            pulsePhase = 0;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            double pulse = (Math.sin(pulsePhase) + 1) / 2;
            double scale = pulsing ? 1 + 0.08 * pulse : 1;
            int width = (int) Math.round(imageWidth * scale);
            int height = (int) Math.round(imageHeight * scale);
            int imageX = x + (getIconWidth() - width) / 2;
            int imageY = y + (getIconHeight() - height) / 2;

            if (pulsing) {
                g.setColor(new Color(255, 210, 70, (int) (50 + 90 * pulse)));
                g.fillRoundRect(x, y, getIconWidth(), getIconHeight(), 12, 12);
            }
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(image, imageX, imageY, width, height, null);
            if (pulsing) {
                g.setComposite(AlphaComposite.SrcAtop.derive((float) (0.08 + 0.2 * pulse)));
                g.setColor(Color.WHITE);
                g.fillRect(imageX, imageY, width, height);
            }
            g.dispose();
        }
    }

    private final class MazeTile extends JLabel {
        private final BufferedImage floorImage;
        private BufferedImage cellImage;
        private boolean floor;
        private boolean stretchCellImage;
        private boolean gate;
        private boolean player;
        private boolean hint;
        private boolean breathingUp;

        MazeTile(BufferedImage floorImage) {
            this.floorImage = floorImage;
            setOpaque(false);
        }

        void setScene(boolean floor, BufferedImage cellImage, boolean stretchCellImage,
                boolean gate, boolean player, boolean hint, boolean breathingUp) {
            this.floor = floor;
            this.cellImage = cellImage;
            this.stretchCellImage = stretchCellImage;
            this.gate = gate;
            this.player = player;
            this.hint = hint;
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
                drawImage(g, cellImage, stretchCellImage, gate);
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

        private void drawImage(Graphics2D graphics, BufferedImage image, boolean stretch,
                boolean gate) {
            int width = getWidth();
            int height = getHeight();
            if (gate) {
                width = Math.max(1, (int) Math.round(width * GATE_SIZE_RATIO));
                height = Math.max(1, (int) Math.round(height * GATE_SIZE_RATIO));
                double scale = Math.min((double) width / image.getWidth(),
                        (double) height / image.getHeight());
                width = Math.max(1, (int) Math.round(image.getWidth() * scale));
                height = Math.max(1, (int) Math.round(image.getHeight() * scale));
            } else if (!stretch) {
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
            int bottomHeight = Math.max(1,
                    (int) Math.round(playerBottomImage.getHeight() * scale));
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
            int hiltWidth = Math.max(1,
                    (int) Math.round(playerHiltImage.getWidth() * topScale));
            int hiltHeight = Math.max(1,
                    (int) Math.round(playerHiltImage.getHeight() * topScale));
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
        private final BufferedImage image;
        private final int thickness;
        private final int sourceStartX;
        private final int sourceStartY;
        private final int innerLeft;
        private final int innerTop;
        private final int innerRight;
        private final int innerBottom;
        private final int sourceEndX;
        private final int sourceEndY;

        ImageFrameBorder(BufferedImage image) {
            this(image, 42, 32, 32, 245, 246, 1802, 1806, 2016, 2016);
        }

        ImageFrameBorder(BufferedImage image, int thickness, int sourceStartX, int sourceStartY,
                int innerLeft, int innerTop, int innerRight, int innerBottom,
                int sourceEndX, int sourceEndY) {
            this.image = image;
            this.thickness = thickness;
            this.sourceStartX = sourceStartX;
            this.sourceStartY = sourceStartY;
            this.innerLeft = innerLeft;
            this.innerTop = innerTop;
            this.innerRight = innerRight;
            this.innerBottom = innerBottom;
            this.sourceEndX = sourceEndX;
            this.sourceEndY = sourceEndY;
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(thickness, thickness, thickness, thickness);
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
            int t = thickness;

            drawSlice(graphics, x, y, x + t, y + t,
                    sourceStartX, sourceStartY, innerLeft, innerTop);
            drawSlice(graphics, right - t, y, right, y + t,
                    innerRight, sourceStartY, sourceEndX, innerTop);
            drawSlice(graphics, x, bottom - t, x + t, bottom,
                    sourceStartX, innerBottom, innerLeft, sourceEndY);
            drawSlice(graphics, right - t, bottom - t, right, bottom,
                    innerRight, innerBottom, sourceEndX, sourceEndY);

            drawSlice(graphics, x + t, y, right - t, y + t,
                    innerLeft, sourceStartY, innerRight, innerTop);
            drawSlice(graphics, x + t, bottom - t, right - t, bottom,
                    innerLeft, innerBottom, innerRight, sourceEndY);
            drawSlice(graphics, x, y + t, x + t, bottom - t,
                    sourceStartX, innerTop, innerLeft, innerBottom);
            drawSlice(graphics, right - t, y + t, right, bottom - t,
                    innerRight, innerTop, sourceEndX, innerBottom);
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
            @Override
            public void actionPerformed(ActionEvent event) {
                if (game.won()) {
                    draw("Exit reached. Restart to play again.");
                    return;
                }
                boolean moved = game.move(dr, dc);
                if (moved) {
                    hint = null;
                    resetHintIdleCue();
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
        resetHintIdleCue();
        if (game.won()) {
            draw("Already at the exit.");
            return;
        }
        try {
            List<Cell> route = game.route();
            hint = route.size() > 1 ? route.get(1) : null;
            draw(hint == null ? "No route to the exit." : "Try the tile marked !");
        } catch (UnsupportedOperationException unfinished) {
            draw(unfinished.getMessage());
        }
    }

    private void draw(String feedback) {
        drawTiles();
        movesLabel.setText("<html><b><font color='#C7A064'>MOVES:</font> "
                + "<font color='#E9E5DC'>" + game.moves() + "</font></b></html>");
        message.setText("<html><b><font color='#E9E5DC'>" + escapeHtml(feedback)
                + "</font></b></html>");
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void drawTiles() {
        Maze maze = game.maze();
        for (int r = 0; r < tiles.length; r++) {
            for (int c = 0; c < tiles[r].length; c++) {
                Cell cell = new Cell(r, c);
                BufferedImage cellImage = null;
                boolean stretch = false;
                boolean gate = false;
                if (cell.equals(maze.start())) {
                    cellImage = startImage;
                    stretch = true;
                    gate = true;
                } else if (cell.equals(maze.exit())) {
                    cellImage = exitImage;
                    stretch = true;
                    gate = true;
                } else if (!maze.open(cell)) {
                    boolean exposedBottom = r == maze.height() - 1
                            || maze.open(new Cell(r + 1, c));
                    cellImage = exposedBottom ? bottomWallImage : wallImage;
                    stretch = true;
                }
                tiles[r][c].setScene(maze.open(cell), cellImage, stretch,
                        gate, cell.equals(game.player()), cell.equals(hint), breathingUp);
            }
        }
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
