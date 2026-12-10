/**
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2026/2027
 * Group Capstone Project
 * Group #1
 * 1 - 5026251067 - Ezra Gavrila Simangunsong (TheOGNecker)
 * 2 - 5026251099 - Raditya Ananda Abe (radityand)
 */

package maze;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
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
    private static final int MAX_GRID_WIDTH = 15;
    private static final int MAX_GRID_HEIGHT = 12;
    private static final double GATE_SIZE_RATIO = 0.95;
    private static final int STATUS_PANEL_HEIGHT = 60;
    private static final int STATUS_PANEL_BOTTOM_OVERLAP = 35;
    private static final int STATUS_PANEL_VERTICAL_OFFSET = 28;
    private static final int BREATH_IN_MILLISECONDS = 650;
    private static final int BREATH_OUT_MILLISECONDS = 950;
    private static final int DEFAULT_VOLUME_PERCENT = 100;
    private static final Color VOLUME_FILL = new Color(212, 155, 56);
    private static final Color VOLUME_HIGHLIGHT = new Color(245, 206, 115);
    private static final Color VOLUME_SHADOW = new Color(143, 94, 30);
    private static int masterVolumePercent = DEFAULT_VOLUME_PERCENT;
    private static boolean masterSoundEnabled = true;

    private final GameState game;
    private final MazeTile[][] tiles;
    private final JLayeredPane gameArea;
    private final JLayeredPane contentLayer;
    private final JLabel movesLabel = new JLabel();
    private final JLabel message = new JLabel();
    private final Border gameFrameBorder;
    private final BufferedImage wallImage;
    private final BufferedImage bottomWallImage;
    private final BufferedImage floorImage;
    private final BufferedImage startImage;
    private final BufferedImage exitImage;
    private final BufferedImage playerBreatheInImage;
    private final BufferedImage playerBreatheOutImage;
    private final BufferedImage soundOnImage;
    private final BufferedImage soundOffImage;
    private final SoundPlayer caveDrips;
    private final SoundPlayer dungeonAmbience;
    private final SoundPlayer footstep;
    private final SoundPlayer frameHit;
    private final SoundPlayer gateClosed;
    private final SoundPlayer gateOpen;
    private final SoundPlayer wallHit;
    private final List<SoundPlayer> soundPlayers;
    private final Timer breathingTimer;
    private final HintIcon hintIcon;
    private final JButton hintButton;
    private final JButton soundButton;
    private final Timer hintIdleTimer;
    private final Timer hintPulseTimer;
    private final Timer hintTilePulseTimer;
    private final Map<String, Action> movementActions = new LinkedHashMap<>();
    private VictoryOverlay victoryOverlay;
    private StartOverlay startOverlay;
    private Maze selectedStartLevel;
    private boolean gameStarted;
    private Cell hint;
    private boolean breathingIn = true;
    private double hintPulsePhase;

    public MazeApp(GameState game) {
        this(game, false);
    }

    private MazeApp(GameState game, boolean gameStarted) {
        super(new BorderLayout());
        this.game = game;
        this.gameStarted = gameStarted;

        wallImage = loadImage("2d-block-grey.jpg");
        bottomWallImage = loadImage("2d-block-grey-bottom.jpg");
        floorImage = loadImage("2d-floor.jpg");
        startImage = loadImage("gate-1-front.png");
        exitImage = loadImage("gate-2-front.png");
        playerBreatheInImage = loadImage("player_standing_breathe_in.png");
        playerBreatheOutImage = loadImage("player_standing_breathe_out.png");
        soundOnImage = trimTransparent(loadImage("sound_on.png"));
        soundOffImage = trimTransparent(loadImage("sound_off.png"));

        caveDrips = new SoundPlayer("cave-drips.wav");
        dungeonAmbience = new SoundPlayer("dungeon-ambience.wav");
        footstep = new SoundPlayer("footstep.wav");
        frameHit = new SoundPlayer("frame-hit.wav");
        gateClosed = new SoundPlayer("gate-closed.wav");
        gateOpen = new SoundPlayer("gate-open.wav");
        wallHit = new SoundPlayer("wall-hit.wav");
        soundPlayers = List.of(caveDrips, dungeonAmbience, footstep,
                frameHit, gateClosed, gateOpen, wallHit);
        applyMasterVolume();

        gameFrameBorder = new ImageFrameBorder(loadImage("frame-thin.jpg"));
        setBorder(gameFrameBorder);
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
        hintButton.setFocusable(false);
        hintButton.addActionListener(event -> showHint());
        bar.add(hintButton);
        JButton reset = textureButton("Restart", "restart.png", 96, 30);
        reset.addActionListener(event -> {
            restartLevel();
        });
        bar.add(reset);
        toolbar.add(bar, BorderLayout.CENTER);

        JPanel audioControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 6));
        audioControls.setOpaque(false);
        soundButton = new JButton();
        soundButton.setPreferredSize(new Dimension(38, 38));
        soundButton.setToolTipText("Toggle sound");
        soundButton.getAccessibleContext().setAccessibleName("Toggle sound");
        soundButton.setBorder(BorderFactory.createEmptyBorder());
        soundButton.setBorderPainted(false);
        soundButton.setContentAreaFilled(false);
        soundButton.setFocusPainted(false);
        soundButton.setFocusable(false);
        soundButton.addActionListener(event -> {
            masterSoundEnabled = !masterSoundEnabled;
            updateSoundButton();
            applyMasterVolume();
        });
        updateSoundButton();
        audioControls.add(soundButton);
        VolumeSlider volumeSlider = new VolumeSlider(
                trimTransparent(loadImage("volume_slider_bar.png")),
                trimTransparent(loadImage("volume_slider_icon.png")),
                masterVolumePercent, value -> {
                    masterVolumePercent = value;
                    applyMasterVolume();
                });
        audioControls.add(volumeSlider);
        toolbar.add(audioControls, BorderLayout.EAST);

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
                grid.setBounds(0, 0, getWidth(), getHeight());
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                g.setPaint(new TexturePaint(wallImage, new Rectangle2D.Double(
                        0, 0, wallImage.getWidth(), wallImage.getHeight())));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
            }

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(MAX_GRID_WIDTH * TILE_SIZE,
                        MAX_GRID_HEIGHT * TILE_SIZE + STATUS_PANEL_BOTTOM_OVERLAP);
            }
        };
        gameArea.setOpaque(true);
        gameArea.setBackground(FLOOR_COLOR);
        gameArea.add(grid, JLayeredPane.DEFAULT_LAYER);

        contentLayer = new JLayeredPane() {
            @Override
            public void doLayout() {
                int toolbarHeight = toolbar.getPreferredSize().height;
                int gameAreaHeight = Math.max(0,
                        getHeight() - MazeApp.this.getInsets().bottom);
                toolbar.setBounds(0, 0, getWidth(), toolbarHeight);
                gameArea.setBounds(0, toolbarHeight, getWidth(),
                        Math.max(0, gameAreaHeight - toolbarHeight));
                int statusHeight = Math.min(STATUS_PANEL_HEIGHT, gameArea.getHeight());
                int statusWidth = Math.max(1, Math.min(560, getWidth() - 16));
                statusPanel.setBounds((getWidth() - statusWidth) / 2,
                        toolbarHeight + gameArea.getHeight() - statusHeight
                                + STATUS_PANEL_VERTICAL_OFFSET,
                        statusWidth, statusHeight);
                if (victoryOverlay != null) {
                    victoryOverlay.setBounds(0, 0, getWidth(), getHeight());
                    victoryOverlay.doLayout();
                }
                if (startOverlay != null) {
                    startOverlay.setBounds(0, 0, getWidth(), getHeight());
                    startOverlay.doLayout();
                }
            }

            @Override
            public Dimension getPreferredSize() {
                Dimension gridSize = gameArea.getPreferredSize();
                Dimension toolbarSize = toolbar.getPreferredSize();
                return new Dimension(Math.max(gridSize.width, toolbarSize.width),
                        gridSize.height + toolbarSize.height);
            }
        };
        contentLayer.add(toolbar, JLayeredPane.DEFAULT_LAYER);
        contentLayer.add(gameArea, JLayeredPane.DEFAULT_LAYER);
        contentLayer.add(statusPanel, JLayeredPane.PALETTE_LAYER);
        if (!gameStarted) {
            setBorder(BorderFactory.createEmptyBorder());
            startOverlay = new StartOverlay(loadImage("start_card_none.jpeg"));
            contentLayer.add(startOverlay, JLayeredPane.MODAL_LAYER);
        }
        add(contentLayer, BorderLayout.CENTER);

        breathingTimer = new Timer(BREATH_IN_MILLISECONDS, event -> {
            breathingIn = !breathingIn;
            ((Timer) event.getSource()).setDelay(breathingIn
                    ? BREATH_IN_MILLISECONDS : BREATH_OUT_MILLISECONDS);
            drawTiles();
        });
        hintPulseTimer = new Timer(30, event -> {
            hintIcon.advancePulse();
            hintButton.repaint();
        });
        hintTilePulseTimer = new Timer(30, event -> {
            hintPulsePhase = (hintPulsePhase + 0.12) % (Math.PI * 2);
            drawTiles();
        });
        hintIdleTimer = new Timer(5000, event -> {
            hintIcon.setPulsing(true);
            hintPulseTimer.start();
            hintButton.repaint();
        });
        hintIdleTimer.setRepeats(false);
        draw("Guide Knight to Exit. Use the arrow keys or buttons.");
    }

    @Override
    public void doLayout() {
        super.doLayout();
        if (contentLayer != null) {
            contentLayer.setSize(contentLayer.getWidth(),
                    contentLayer.getHeight() + getInsets().bottom);
            contentLayer.doLayout();
        }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        installMovementKeys();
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
        hintTilePulseTimer.stop();
        hintIcon.setPulsing(false);
        for (MazeTile[] row : tiles) {
            for (MazeTile tile : row) {
                tile.stopBounce();
            }
        }
        for (SoundPlayer sound : soundPlayers) {
            sound.stop();
        }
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

    private static BufferedImage trimTransparent(BufferedImage image) {
        int left = image.getWidth();
        int top = image.getHeight();
        int right = -1;
        int bottom = -1;
        int[] row = new int[image.getWidth()];
        for (int y = 0; y < image.getHeight(); y++) {
            image.getRGB(0, y, image.getWidth(), 1, row, 0, image.getWidth());
            for (int x = 0; x < image.getWidth(); x++) {
                if ((row[x] >>> 24) > 8) {
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        if (right < left || bottom < top) {
            throw new IllegalStateException("Image contains no visible pixels.");
        }
        return image.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }

    private void updateSoundButton() {
        BufferedImage icon = masterSoundEnabled ? soundOnImage : soundOffImage;
        soundButton.setIcon(new ImageIcon(icon.getScaledInstance(30, 30, Image.SCALE_SMOOTH)));
        soundButton.setToolTipText(masterSoundEnabled ? "Mute sound" : "Enable sound");
    }

    private void applyMasterVolume() {
        float decibels = masterSoundEnabled
                ? (masterVolumePercent == 0 ? -80f
                        : (float) (20 * Math.log10(masterVolumePercent / 100.0)))
                : -80f;
        for (SoundPlayer sound : soundPlayers) {
            sound.setVolume(decibels);
        }
    }

    private void installMovementKeys() {
        JRootPane rootPane = SwingUtilities.getRootPane(this);
        if (rootPane == null) return;
        InputMap input = rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actions = rootPane.getActionMap();
        for (Map.Entry<String, Action> entry : movementActions.entrySet()) {
            input.put(KeyStroke.getKeyStroke(entry.getKey()), entry.getKey());
            actions.put(entry.getKey(), entry.getValue());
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
        button.setFocusable(false);
        group.add(button);
        button.setSelected(game.maze() == level);
        button.addActionListener(event -> selectLevel(level));
        panel.add(button);
    }

    private void selectLevel(Maze level) {
        if (game.maze() == level) return;
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window instanceof JFrame frame) {
            frame.setContentPane(new MazeApp(new GameState(level, new BfsFinder()), true));
            frame.revalidate();
            frame.repaint();
        }
    }

    private void startSelectedGame() {
        if (selectedStartLevel == null) return;
        if (game.maze() != selectedStartLevel) {
            selectLevel(selectedStartLevel);
            return;
        }

        gameStarted = true;
        contentLayer.remove(startOverlay);
        startOverlay = null;
        setBorder(gameFrameBorder);
        revalidate();
        contentLayer.revalidate();
        doLayout();
        contentLayer.repaint();
        resetHintIdleCue();
    }

    private void chooseLevel(Maze level) {
        if (game.maze() == level) {
            restartLevel();
        } else {
            selectLevel(level);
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
        if (gameStarted && isDisplayable() && !game.won()) {
            hintIdleTimer.start();
        }
    }

    private void restartLevel() {
        game.reset();
        hint = null;
        hintTilePulseTimer.stop();
        hintPulsePhase = 0;
        for (MazeTile[] row : tiles) {
            for (MazeTile tile : row) {
                tile.stopBounce();
            }
        }
        if (victoryOverlay != null) {
            contentLayer.remove(victoryOverlay);
            victoryOverlay = null;
            setBorder(gameFrameBorder);
            contentLayer.revalidate();
            contentLayer.repaint();
        }
        resetHintIdleCue();
        gateOpen.play();
        draw("Restarted.");
    }

    private void showVictoryOverlay() {
        if (victoryOverlay != null) return;
        hintIdleTimer.stop();
        hintPulseTimer.stop();
        hintTilePulseTimer.stop();
        String cardName = game.maze() == DEMO ? "ending_card_demo.jpeg"
                : game.maze() == EASY ? "ending_card_easy.jpeg"
                : game.maze() == MEDIUM ? "ending_card_medium.jpeg"
                : "ending_card_hard.jpeg";
        victoryOverlay = new VictoryOverlay(loadImage(cardName));
        setBorder(BorderFactory.createEmptyBorder());
        contentLayer.add(victoryOverlay, JLayeredPane.MODAL_LAYER);
        revalidate();
        contentLayer.revalidate();
        contentLayer.doLayout();
        contentLayer.repaint();
        victoryOverlay.startAnimation();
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

    private static final class VolumeSlider extends JPanel {
        private final BufferedImage trackImage;
        private final BufferedImage handleImage;
        private final IntConsumer onChange;
        private int value;

        VolumeSlider(BufferedImage trackImage, BufferedImage handleImage, int value,
                IntConsumer onChange) {
            this.trackImage = trackImage;
            this.handleImage = handleImage;
            this.value = value;
            this.onChange = onChange;
            setPreferredSize(new Dimension(174, 38));
            setOpaque(false);
            setFocusable(true);
            getAccessibleContext().setAccessibleName("Master volume");
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent event) {
                    updateValue(event.getX());
                }

                @Override
                public void mouseDragged(MouseEvent event) {
                    updateValue(event.getX());
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        private void updateValue(int x) {
            int left = (int) Math.round(getWidth() * 0.055);
            int right = (int) Math.round(getWidth() * 0.94);
            int next = (int) Math.round(100.0
                    * Math.max(0, Math.min(right - left, x - left)) / (right - left));
            if (next != value) {
                value = next;
                onChange.accept(value);
                repaint();
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int width = getWidth();
            int height = getHeight();
            g.drawImage(trackImage, 0, 0, width, height, null);

            int left = (int) Math.round(width * 0.055);
            int right = (int) Math.round(width * 0.94);
            int fillWidth = (right - left) * value / 100;
            int fillHeight = Math.max(3, height / 9);
            int fillY = (height - fillHeight) / 2;
            g.setColor(VOLUME_FILL);
            g.fillRect(left, fillY, fillWidth, fillHeight);
            if (fillWidth > 0) {
                g.setColor(VOLUME_HIGHLIGHT);
                g.drawLine(left, fillY, left + fillWidth - 1, fillY);
                g.setColor(VOLUME_SHADOW);
                g.drawLine(left, fillY + fillHeight - 1,
                        left + fillWidth - 1, fillY + fillHeight - 1);
            }

            int handleSize = 26;
            int handleCenter = left + fillWidth;
            g.drawImage(handleImage, handleCenter - handleSize / 2,
                    (height - handleSize) / 2, handleSize, handleSize, null);
            g.dispose();
        }
    }

    private final class StartOverlay extends JPanel {
        private BufferedImage cardImage;
        private final JButton startButton = hotspot("Start", MazeApp.this::startSelectedGame);
        private final JButton demoButton = hotspot("Demo",
                () -> selectLevel(DEMO, "demo"));
        private final JButton easyButton = hotspot("Easy",
                () -> selectLevel(EASY, "easy"));
        private final JButton mediumButton = hotspot("Medium",
                () -> selectLevel(MEDIUM, "medium"));
        private final JButton hardButton = hotspot("Hard",
                () -> selectLevel(HARD, "hard"));

        StartOverlay(BufferedImage initialImage) {
            cardImage = initialImage;
            setLayout(null);
            setOpaque(false);
            add(startButton);
            add(demoButton);
            add(easyButton);
            add(mediumButton);
            add(hardButton);
        }

        private JButton hotspot(String name, Runnable action) {
            JButton button = new JButton();
            button.setOpaque(false);
            button.setContentAreaFilled(false);
            button.setBorderPainted(false);
            button.setFocusPainted(false);
            button.setFocusable(false);
            button.setToolTipText(name);
            button.getAccessibleContext().setAccessibleName(name);
            button.addActionListener(event -> action.run());
            return button;
        }

        private void selectLevel(Maze level, String name) {
            selectedStartLevel = level;
            cardImage = loadImage("start_card_" + name + ".jpeg");
            repaint();
        }

        @Override
        public void doLayout() {
            JButton[] buttons = {startButton, demoButton, easyButton, mediumButton, hardButton};
            double[][] regions = {
                {0.15, 0.34, 0.81, 0.94},
                {0.35, 0.48, 0.81, 0.93},
                {0.48, 0.60, 0.81, 0.93},
                {0.60, 0.73, 0.81, 0.93},
                {0.73, 0.86, 0.81, 0.93}
            };
            for (int i = 0; i < buttons.length; i++) {
                double[] region = regions[i];
                int x = (int) Math.round(region[0] * getWidth());
                int y = (int) Math.round(region[2] * getHeight());
                int right = (int) Math.round(region[1] * getWidth());
                int bottom = (int) Math.round(region[3] * getHeight());
                buttons[i].setBounds(x, y, right - x, bottom - y);
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(cardImage, 0, 0, getWidth(), getHeight(), null);
            g.dispose();
        }
    }

    private final class VictoryOverlay extends JPanel {
        private static final int ANIMATION_MILLISECONDS = 700;
        private final BufferedImage cardImage;
        private final JButton restartButton = hotspot("Restart", MazeApp.this::restartLevel);
        private final JButton demoButton = hotspot("Demo", () -> chooseLevel(DEMO));
        private final JButton easyButton = hotspot("Easy", () -> chooseLevel(EASY));
        private final JButton mediumButton = hotspot("Medium", () -> chooseLevel(MEDIUM));
        private final JButton hardButton = hotspot("Hard", () -> chooseLevel(HARD));
        private final Timer animationTimer;
        private long animationStart;
        private double scale = 0.78;
        private float opacity;

        VictoryOverlay(BufferedImage cardImage) {
            this.cardImage = cardImage;
            setLayout(null);
            setOpaque(false);
            for (JButton button : List.of(restartButton, demoButton, easyButton,
                    mediumButton, hardButton)) {
                button.setEnabled(false);
                add(button);
            }
            animationTimer = new Timer(16, event -> animate());
        }

        private JButton hotspot(String name, Runnable action) {
            JButton button = new JButton();
            button.setOpaque(false);
            button.setContentAreaFilled(false);
            button.setBorderPainted(false);
            button.setFocusPainted(false);
            button.setFocusable(false);
            button.setToolTipText(name);
            button.getAccessibleContext().setAccessibleName(name);
            button.addActionListener(event -> action.run());
            return button;
        }

        void startAnimation() {
            animationStart = System.nanoTime();
            animationTimer.start();
        }

        @Override
        public void removeNotify() {
            animationTimer.stop();
            super.removeNotify();
        }

        private void animate() {
            double progress = Math.min(1,
                    (System.nanoTime() - animationStart)
                            / (ANIMATION_MILLISECONDS * 1_000_000.0));
            double shifted = progress - 1;
            double eased = 1 + 2.70158 * shifted * shifted * shifted
                    + 1.70158 * shifted * shifted;
            scale = 0.78 + 0.22 * eased;
            opacity = (float) Math.min(1, progress * 2.5);
            if (progress >= 1) {
                scale = 1;
                opacity = 1;
                animationTimer.stop();
                for (Component component : getComponents()) {
                    component.setEnabled(true);
                }
            }
            layoutHotspots();
            repaint();
        }

        @Override
        public void doLayout() {
            layoutHotspots();
        }

        private void layoutHotspots() {
            double centerX = getWidth() / 2.0;
            double centerY = getHeight() / 2.0;
            JButton[] buttons = {restartButton, demoButton, easyButton, mediumButton, hardButton};
            double[][] regions = {
                {0.15, 0.34, 0.83, 0.95},
                {0.36, 0.48, 0.83, 0.95},
                {0.49, 0.60, 0.83, 0.95},
                {0.61, 0.73, 0.83, 0.95},
                {0.74, 0.86, 0.83, 0.95}
            };
            for (int i = 0; i < buttons.length; i++) {
                double[] region = regions[i];
                int x = (int) Math.round(centerX + (region[0] * getWidth() - centerX) * scale);
                int y = (int) Math.round(centerY + (region[2] * getHeight() - centerY) * scale);
                int right = (int) Math.round(centerX + (region[1] * getWidth() - centerX) * scale);
                int bottom = (int) Math.round(centerY + (region[3] * getHeight() - centerY) * scale);
                buttons[i].setBounds(x, y, right - x, bottom - y);
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setColor(new Color(0, 0, 0, 190));
            g.fillRect(0, 0, getWidth(), getHeight());
            int width = (int) Math.round(getWidth() * scale);
            int height = (int) Math.round(getHeight() * scale);
            int x = (getWidth() - width) / 2;
            int y = (getHeight() - height) / 2;
            g.setComposite(AlphaComposite.SrcOver.derive(opacity));
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(cardImage, x, y, width, height, null);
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
        private int bounceX;
        private int bounceY;
        private int bounceDr;
        private int bounceDc;
        private long bounceStart;
        private Timer bounceTimer;

        MazeTile(BufferedImage floorImage) {
            this.floorImage = floorImage;
            setOpaque(false);
        }

        void setScene(boolean floor, BufferedImage cellImage, boolean stretchCellImage,
                boolean gate, boolean player, boolean hint) {
            this.floor = floor;
            this.cellImage = cellImage;
            this.stretchCellImage = stretchCellImage;
            this.gate = gate;
            this.player = player;
            this.hint = hint;
            repaint();
        }

        void bounce(int dr, int dc) {
            bounceDr = dr;
            bounceDc = dc;
            bounceX = -dc * 7;
            bounceY = -dr * 7;
            bounceStart = System.nanoTime();
            if (bounceTimer == null) {
                bounceTimer = new Timer(16, event -> updateBounce());
            }
            bounceTimer.restart();
        }

        void stopBounce() {
            if (bounceTimer != null) {
                bounceTimer.stop();
            }
            bounceX = 0;
            bounceY = 0;
        }

        private void updateBounce() {
            double progress = (System.nanoTime() - bounceStart) / 180_000_000.0;
            if (progress >= 1) {
                stopBounce();
                repaint();
                return;
            }
            double decay = 1 - progress;
            bounceX = (int) Math.round(-bounceDc * 7 * decay);
            bounceY = (int) Math.round(-bounceDr * 7 * decay);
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
                double pulse = (Math.sin(hintPulsePhase) + 1) / 2;
                float fontSize = (float) Math.max(18, Math.min(42, getHeight() * 0.48))
                        * (float) (0.85 + pulse * 0.3);
                Font font = getFont().deriveFont(Font.BOLD, fontSize);
                GlyphVector glyph = font.createGlyphVector(g.getFontRenderContext(), "!");
                Rectangle2D bounds = glyph.getVisualBounds();
                float x = (float) ((getWidth() - bounds.getWidth()) / 2 - bounds.getX());
                float baseline = (float) ((getHeight() - bounds.getHeight()) / 2 - bounds.getY());
                Shape mark = glyph.getOutline(x, baseline);

                g.setStroke(new BasicStroke(Math.max(2f, fontSize * 0.12f),
                        BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(new Color(255, 175, 35, (int) (55 + pulse * 130)));
                g.draw(mark);
                g.setColor(new Color(255, (int) (185 + pulse * 65),
                        (int) (45 + pulse * 165)));
                g.fill(mark);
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
            BufferedImage image = breathingIn ? playerBreatheInImage : playerBreatheOutImage;
            double scale = Math.min((double) (getWidth() - 6) / image.getWidth(),
                    (double) (getHeight() - 6) / image.getHeight());
            int width = Math.max(1, (int) Math.round(image.getWidth() * scale));
            int height = Math.max(1, (int) Math.round(image.getHeight() * scale));
            int x = (getWidth() - width) / 2 + bounceX;
            int y = (getHeight() - height) / 2 + bounceY;
            graphics.drawImage(image, x, y, width, height, null);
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
        button.setFocusable(false);
        return button;
    }

    private void direction(JPanel bar, String label, String key, String image, int dr, int dc) {
        Action action = new AbstractAction(label) {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (!gameStarted) return;
                if (game.won()) {
                    draw("Exit reached. Restart to play again.");
                    return;
                }
                boolean moved = game.move(dr, dc);
                if (moved) {
                    hint = null;
                    hintTilePulseTimer.stop();
                    resetHintIdleCue();
                    if (game.won()) {
                        gateClosed.play();
                    } else {
                        footstep.play(250);
                    }
                } else {
                    tiles[game.player().row()][game.player().col()].bounce(dr, dc);
                    Cell destination = game.player().offset(dr, dc);
                    if (destination.row() < 0 || destination.row() >= game.maze().height()
                            || destination.col() < 0 || destination.col() >= game.maze().width()) {
                        frameHit.play();
                    } else if (!game.maze().open(destination)) {
                        wallHit.play();
                    }
                }
                draw(game.won() ? "Exit reached!" : moved ? "Keep exploring." : "No move.");
                if (game.won()) {
                    showVictoryOverlay();
                }
            }
        };
        JButton button = textureButton(label, image, 40, 40);
        button.setFocusable(false);
        button.addActionListener(action);
        bar.add(button);
        movementActions.put(key, action);
    }

    private void showHint() {
        if (!gameStarted) return;
        resetHintIdleCue();
        if (game.won()) {
            draw("Already at the exit.");
            return;
        }
        try {
            List<Cell> route = game.route();
            hint = route.size() > 1 ? route.get(1) : null;
            hintPulsePhase = 0;
            if (hint == null) {
                hintTilePulseTimer.stop();
            } else {
                hintTilePulseTimer.start();
            }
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
                        gate, cell.equals(game.player()), cell.equals(hint));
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
