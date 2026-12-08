package DinoGame;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;


public class DinoRunGame extends JPanel implements ActionListener, KeyListener {

    private static final int WIDTH = 900;
    private static final int HEIGHT = 340;
    private static final int GROUND_Y = 272;
    private static final int DINO_X = 72;

    // Physics constants (units in pixels & seconds)
    private static final double GRAVITY = 2350.0;
    private static final double JUMP_VELOCITY = -760.0;
    private static final double FAST_FALL_MULTIPLIER = 2.4;
    private static final double BASE_SPEED = 390.0;
    private static final double MAX_SPEED = 860.0;
    private static final double SPEED_ACCEL = 11.5;

    private enum GameState {
        TITLE, PLAYING, PAUSED, GAME_OVER
    }

    private enum ObstacleType {
        CACTUS_SMALL_1,
        CACTUS_SMALL_2,
        CACTUS_SMALL_3,
        CACTUS_TALL_1,
        CACTUS_TALL_2,
        PTERODACTYL
    }

    private static final class Obstacle {
        double x;
        int y;
        int width;
        int height;
        ObstacleType type;
        double animTimer;
        int animFrame;

        Obstacle(double x, int y, int width, int height, ObstacleType type) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.type = type;
        }

        Rectangle getHitbox() {
            // Slightly inset hitbox for fair near-misses
            int insetX = type == ObstacleType.PTERODACTYL ? 6 : 4;
            int insetY = type == ObstacleType.PTERODACTYL ? 8 : 5;
            return new Rectangle(
                    (int) Math.round(x) + insetX,
                    y + insetY,
                    Math.max(8, width - insetX * 2),
                    Math.max(8, height - insetY * 2)
            );
        }
    }

    private static final class Cloud {
        double x;
        int y;
        double speedFactor;

        Cloud(double x, int y, double speedFactor) {
            this.x = x;
            this.y = y;
            this.speedFactor = speedFactor;
        }
    }

    private static final class GroundBump {
        double x;
        int yOffset;
        int width;
        int height;

        GroundBump(double x, int yOffset, int width, int height) {
            this.x = x;
            this.yOffset = yOffset;
            this.width = width;
            this.height = height;
        }
    }

    private static final class Star {
        double x;
        int y;
        int size;

        Star(double x, int y, int size) {
            this.x = x;
            this.y = y;
            this.size = size;
        }
    }

    // Iconic 2-px-per-cell pixel matrices for T-Rex
    private static final String[] DINO_IDLE = {
            "..........########",
            ".........#########",
            ".........##.######",
            ".........#########",
            ".........#########",
            ".........#####....",
            ".........########.",
            "#.......######....",
            "#......########...",
            "##....###########.",
            "###..#########..#.",
            "##############....",
            ".############.....",
            "..##########......",
            "...########.......",
            "....###..##.......",
            "....##....#.......",
            "....##....#.......",
            "....###...##......"
    };

    private static final String[] DINO_RUN_1 = {
            "..........########",
            ".........#########",
            ".........##.######",
            ".........#########",
            ".........#########",
            ".........#####....",
            ".........########.",
            "#.......######....",
            "#......########...",
            "##....###########.",
            "###..#########..#.",
            "##############....",
            ".############.....",
            "..##########......",
            "...########.......",
            "....###..##.......",
            "....##....###.....",
            "....##............",
            "....###..........."
    };

    private static final String[] DINO_RUN_2 = {
            "..........########",
            ".........#########",
            ".........##.######",
            ".........#########",
            ".........#########",
            ".........#####....",
            ".........########.",
            "#.......######....",
            "#......########...",
            "##....###########.",
            "###..#########..#.",
            "##############....",
            ".############.....",
            "..##########......",
            "...########.......",
            "....###..##.......",
            ".....###..#.......",
            "..........#.......",
            "..........##......"
    };

    private static final String[] DINO_CRASHED = {
            "..........########",
            ".........#########",
            ".........#..######",
            ".........#.#######",
            ".........#########",
            ".........#####....",
            ".........########.",
            "#.......######....",
            "#......########...",
            "##....###########.",
            "###..#########..#.",
            "##############....",
            ".############.....",
            "..##########......",
            "...########.......",
            "....###..##.......",
            "....##....#.......",
            "....##....#.......",
            "....###...##......"
    };

    private static final String[] DINO_DUCK_1 = {
            "................########",
            "...............#########",
            "...............##.######",
            "...............#########",
            "#....##################.",
            "##..###################.",
            "###################.....",
            ".##################.....",
            "..###############.......",
            "...###########..........",
            "....###...##............",
            "....##.....###..........",
            "....###................."
    };

    private static final String[] DINO_DUCK_2 = {
            "................########",
            "...............#########",
            "...............##.######",
            "...............#########",
            "#....##################.",
            "##..###################.",
            "###################.....",
            ".##################.....",
            "..###############.......",
            "...###########..........",
            "....###...##............",
            ".....###...#............",
            "...........##..........."
    };

    private static final String[] CACTUS_SMALL = {
            "...##...",
            "..####..",
            "..####..",
            "#..##..#",
            "##.##.##",
            "##.##.##",
            "#####.##",
            ".####.##",
            "...#####",
            "...####.",
            "...##...",
            "...##...",
            "...##...",
            "...##...",
            "...##..."
    };

    private static final String[] CACTUS_TALL = {
            "....##....",
            "...####...",
            "...####...",
            "...####...",
            "#..####...",
            "##.####..#",
            "##.####.##",
            "##.####.##",
            "#######.##",
            ".######.##",
            "...#######",
            "...######.",
            "...####...",
            "...####...",
            "...####...",
            "...####...",
            "...####...",
            "...####...",
            "...####...",
            "...####...",
            "...####..."
    };

    private static final String[] PTERO_1 = {
            "....##..........",
            "...###..........",
            "..#####.........",
            ".######.........",
            "########..##....",
            "..##########....",
            "...############.",
            ".....#########..",
            ".......#####...."
    };

    private static final String[] PTERO_2 = {
            ".......####.....",
            "......####......",
            "..#####.........",
            ".######.........",
            "########..##....",
            "..##########....",
            "...############.",
            ".....#########..",
            ".......#####...."
    };

    private final Timer loopTimer;
    private final Random random = new Random();

    private GameState state = GameState.TITLE;
    private long lastTickNanos;

    // Dino state
    private double dinoY; // top-left Y of standing dino sprite
    private double dinoVy;
    private boolean isGrounded = true;
    private boolean isDucking = false;
    private boolean jumpHeld = false;
    private boolean duckHeld = false;
    private double jumpBufferTimer = 0.0;
    private double legAnimTimer = 0.0;
    private int legFrame = 0;

    // World & progression
    private double speed = BASE_SPEED;
    private double distanceScore = 0.0;
    private int score = 0;
    private int highScore = 0;
    private int lastMilestone = 0;
    private double milestoneFlashTimer = 0.0;
    private int milestoneDisplayScore = 0;

    // Day/Night transition (0.0 = day, 1.0 = night)
    private double nightMix = 0.0;
    private boolean muted = false;

    // Entities
    private final List<Obstacle> obstacles = new ArrayList<>();
    private final List<Cloud> clouds = new ArrayList<>();
    private final List<GroundBump> groundBumps = new ArrayList<>();
    private final List<Star> stars = new ArrayList<>();
    private double nextObstacleSpawnGap = 420.0;

    public DinoRunGame() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setFocusable(true);
        setDoubleBuffered(true);
        addKeyListener(this);

        initScenery();
        resetRun(false);

        lastTickNanos = System.nanoTime();
        loopTimer = new Timer(16, this);
        loopTimer.start();
    }

    private void initScenery() {
        clouds.clear();
        for (int i = 0; i < 4; i++) {
            clouds.add(new Cloud(180 + i * 230, 52 + random.nextInt(70), 0.16 + random.nextDouble() * 0.08));
        }
        groundBumps.clear();
        for (int i = 0; i < 42; i++) {
            groundBumps.add(new GroundBump(
                    i * 24 + random.nextInt(14),
                    4 + random.nextInt(14),
                    2 + random.nextInt(6),
                    2
            ));
        }
        stars.clear();
        for (int i = 0; i < 18; i++) {
            stars.add(new Star(random.nextInt(WIDTH), 28 + random.nextInt(125), random.nextBoolean() ? 2 : 3));
        }
    }

    private void resetRun(boolean startImmediately) {
        int standingHeight = DINO_IDLE.length * 2;
        dinoY = GROUND_Y - standingHeight;
        dinoVy = 0.0;
        isGrounded = true;
        isDucking = false;
        jumpBufferTimer = 0.0;
        speed = BASE_SPEED;
        distanceScore = 0.0;
        score = 0;
        lastMilestone = 0;
        milestoneFlashTimer = 0.0;
        obstacles.clear();
        nextObstacleSpawnGap = 440.0;
        state = startImmediately ? GameState.PLAYING : GameState.TITLE;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        long now = System.nanoTime();
        double dt = Math.min((now - lastTickNanos) / 1_000_000_000.0, 0.05);
        lastTickNanos = now;

        if (state == GameState.PLAYING) {
            updateGame(dt);
        }
        repaint();
    }

    private void updateGame(double dt) {
        // Speed ramp
        speed = Math.min(MAX_SPEED, speed + SPEED_ACCEL * dt);

        // Score calculation
        distanceScore += speed * dt * 0.025;
        score = (int) Math.floor(distanceScore);
        if (score > highScore) {
            highScore = score;
        }

        // 100-point milestone chime & flash
        int milestone = (score / 100) * 100;
        if (milestone > 0 && milestone > lastMilestone) {
            lastMilestone = milestone;
            milestoneDisplayScore = milestone;
            milestoneFlashTimer = 0.8;
            playTone(784, 70, 0.08);
            playTone(1046, 110, 0.08);
        }
        if (milestoneFlashTimer > 0) {
            milestoneFlashTimer = Math.max(0.0, milestoneFlashTimer - dt);
        }

        // Day/Night cycle: invert every 700 points for 250 points
        int cyclePos = score % 950;
        double targetNight = (cyclePos >= 700) ? 1.0 : 0.0;
        nightMix += (targetNight - nightMix) * Math.min(1.0, dt * 3.0);

        // Jump buffer
        if (jumpBufferTimer > 0) {
            jumpBufferTimer = Math.max(0.0, jumpBufferTimer - dt);
        }

        isDucking = duckHeld && isGrounded;

        if (jumpBufferTimer > 0 && isGrounded && !isDucking) {
            dinoVy = JUMP_VELOCITY;
            isGrounded = false;
            jumpBufferTimer = 0.0;
            playTone(520, 65, 0.07);
        }

        // Vertical physics
        int standingHeight = DINO_IDLE.length * 2;
        int groundTopY = GROUND_Y - standingHeight;

        if (!isGrounded) {
            double grav = GRAVITY;
            if (duckHeld) {
                grav *= FAST_FALL_MULTIPLIER;
            } else if (!jumpHeld && dinoVy < -140.0) {
                // Variable jump height when key released early
                grav *= 1.85;
            }
            dinoVy += grav * dt;
            dinoY += dinoVy * dt;

            if (dinoY >= groundTopY) {
                dinoY = groundTopY;
                dinoVy = 0.0;
                isGrounded = true;
                isDucking = duckHeld;
            }
        }

        // Leg animation
        legAnimTimer += dt * (speed / BASE_SPEED);
        if (legAnimTimer >= 0.09) {
            legAnimTimer = 0.0;
            legFrame = 1 - legFrame;
        }

        // Scenery scrolling
        for (Cloud cloud : clouds) {
            cloud.x -= speed * cloud.speedFactor * dt;
            if (cloud.x < -70) {
                cloud.x = WIDTH + 40 + random.nextInt(120);
                cloud.y = 44 + random.nextInt(80);
            }
        }
        for (GroundBump bump : groundBumps) {
            bump.x -= speed * dt;
            if (bump.x < -16) {
                bump.x = WIDTH + random.nextInt(24);
                bump.yOffset = 4 + random.nextInt(14);
                bump.width = 2 + random.nextInt(7);
            }
        }
        if (nightMix > 0.1) {
            for (Star star : stars) {
                star.x -= speed * 0.05 * dt;
                if (star.x < -8) {
                    star.x = WIDTH + random.nextInt(40);
                }
            }
        }

        // Obstacles update & spawn
        nextObstacleSpawnGap -= speed * dt;
        if (nextObstacleSpawnGap <= 0) {
            spawnObstacle();
            double minGap = Math.max(250.0, speed * 0.56);
            double maxGap = minGap + 240.0;
            nextObstacleSpawnGap = minGap + random.nextDouble() * (maxGap - minGap);
        }

        Iterator<Obstacle> it = obstacles.iterator();
        while (it.hasNext()) {
            Obstacle obs = it.next();
            double obsSpeed = obs.type == ObstacleType.PTERODACTYL ? speed * 1.12 : speed;
            obs.x -= obsSpeed * dt;
            obs.animTimer += dt;
            if (obs.animTimer >= 0.16) {
                obs.animTimer = 0.0;
                obs.animFrame = 1 - obs.animFrame;
            }
            if (obs.x + obs.width < -30) {
                it.remove();
            }
        }

        // Collision check
        Rectangle dinoHitbox = getDinoHitbox();
        for (Obstacle obs : obstacles) {
            if (dinoHitbox.intersects(obs.getHitbox())) {
                state = GameState.GAME_OVER;
                playTone(170, 160, 0.10);
                break;
            }
        }
    }

    private void spawnObstacle() {
        boolean allowPtero = score >= 250;
        int roll = random.nextInt(allowPtero ? 7 : 5);
        ObstacleType type;
        switch (roll) {
            case 0:
                type = ObstacleType.CACTUS_SMALL_1;
                break;
            case 1:
                type = ObstacleType.CACTUS_SMALL_2;
                break;
            case 2:
                type = ObstacleType.CACTUS_SMALL_3;
                break;
            case 3:
                type = ObstacleType.CACTUS_TALL_1;
                break;
            case 4:
                type = ObstacleType.CACTUS_TALL_2;
                break;
            default:
                type = ObstacleType.PTERODACTYL;
                break;
        }

        int scale = 2;
        if (type == ObstacleType.PTERODACTYL) {
            int w = PTERO_1[0].length() * scale;
            int h = PTERO_1.length * scale;
            int[] heights = {GROUND_Y - h - 4, GROUND_Y - h - 26, GROUND_Y - h - 54};
            int y = heights[random.nextInt(heights.length)];
            obstacles.add(new Obstacle(WIDTH + 20, y, w, h, type));
        } else {
            boolean tall = (type == ObstacleType.CACTUS_TALL_1 || type == ObstacleType.CACTUS_TALL_2);
            String[] sprite = tall ? CACTUS_TALL : CACTUS_SMALL;
            int count = 1;
            if (type == ObstacleType.CACTUS_SMALL_2 || type == ObstacleType.CACTUS_TALL_2) {
                count = 2;
            } else if (type == ObstacleType.CACTUS_SMALL_3) {
                count = 3;
            }
            int unitW = sprite[0].length() * scale;
            int totalW = unitW * count + (count - 1) * 2;
            int h = sprite.length * scale;
            obstacles.add(new Obstacle(WIDTH + 20, GROUND_Y - h, totalW, h, type));
        }
    }

    private Rectangle getDinoHitbox() {
        if (isDucking) {
            int w = DINO_DUCK_1[0].length() * 2;
            int h = DINO_DUCK_1.length * 2;
            int y = GROUND_Y - h;
            return new Rectangle(DINO_X + 6, y + 4, w - 12, h - 6);
        }
        int w = DINO_IDLE[0].length() * 2;
        int h = DINO_IDLE.length * 2;
        return new Rectangle(DINO_X + 7, (int) Math.round(dinoY) + 4, w - 14, h - 6);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        Color bg = lerpColor(new Color(247, 247, 247), new Color(24, 24, 27), nightMix);
        Color fg = lerpColor(new Color(83, 83, 83), new Color(228, 228, 231), nightMix);
        Color muted = lerpColor(new Color(145, 145, 145), new Color(113, 113, 122), nightMix);

        g2.setColor(bg);
        g2.fillRect(0, 0, WIDTH, HEIGHT);

        // Night stars & crescent moon
        if (nightMix > 0.08) {
            g2.setColor(withAlpha(fg, (float) Math.min(1.0, nightMix * 0.65)));
            for (Star star : stars) {
                g2.fillRect((int) star.x, star.y, star.size, star.size);
            }
            g2.fillOval(WIDTH - 160, 44, 24, 24);
            g2.setColor(bg);
            g2.fillOval(WIDTH - 152, 40, 22, 22);
        }

        // Clouds
        g2.setColor(withAlpha(muted, 0.55f));
        for (Cloud cloud : clouds) {
            int cx = (int) cloud.x;
            int cy = cloud.y;
            g2.fillRect(cx + 8, cy, 24, 6);
            g2.fillRect(cx, cy + 4, 42, 6);
            g2.fillRect(cx + 6, cy + 8, 30, 4);
        }

        // Ground horizon & pebbles
        g2.setColor(fg);
        g2.fillRect(0, GROUND_Y, WIDTH, 2);
        g2.setColor(muted);
        for (GroundBump bump : groundBumps) {
            g2.fillRect((int) bump.x, GROUND_Y + bump.yOffset, bump.width, bump.height);
        }

        // Obstacles
        g2.setColor(fg);
        for (Obstacle obs : obstacles) {
            if (obs.type == ObstacleType.PTERODACTYL) {
                String[] sprite = obs.animFrame == 0 ? PTERO_1 : PTERO_2;
                drawPixelMap(g2, sprite, (int) Math.round(obs.x), obs.y, 2, fg);
            } else {
                boolean tall = (obs.type == ObstacleType.CACTUS_TALL_1 || obs.type == ObstacleType.CACTUS_TALL_2);
                String[] sprite = tall ? CACTUS_TALL : CACTUS_SMALL;
                int count = 1;
                if (obs.type == ObstacleType.CACTUS_SMALL_2 || obs.type == ObstacleType.CACTUS_TALL_2) {
                    count = 2;
                } else if (obs.type == ObstacleType.CACTUS_SMALL_3) {
                    count = 3;
                }
                int unitW = sprite[0].length() * 2;
                for (int i = 0; i < count; i++) {
                    drawPixelMap(g2, sprite, (int) Math.round(obs.x) + i * (unitW + 2), obs.y, 2, fg);
                }
            }
        }

        // Dinosaur
        String[] dinoSprite;
        int drawY;
        if (state == GameState.GAME_OVER) {
            dinoSprite = DINO_CRASHED;
            drawY = (int) Math.round(dinoY);
        } else if (isDucking) {
            dinoSprite = (legFrame == 0) ? DINO_DUCK_1 : DINO_DUCK_2;
            drawY = GROUND_Y - dinoSprite.length * 2;
        } else if (!isGrounded || state == GameState.TITLE) {
            dinoSprite = DINO_IDLE;
            drawY = (int) Math.round(dinoY);
        } else {
            dinoSprite = (legFrame == 0) ? DINO_RUN_1 : DINO_RUN_2;
            drawY = (int) Math.round(dinoY);
        }
        drawPixelMap(g2, dinoSprite, DINO_X, drawY, 2, fg);

        // HUD: HI-SCORE & SCORE
        g2.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
        int shownScore = (milestoneFlashTimer > 0) ? milestoneDisplayScore : score;
        boolean hideFlash = milestoneFlashTimer > 0 && ((int) (milestoneFlashTimer * 10) % 2 == 1);

        String hiText = String.format("HI %05d", highScore);
        String scoreText = String.format("%05d", shownScore);

        g2.setColor(muted);
        g2.drawString(hiText, WIDTH - 210, 40);
        if (!hideFlash) {
            g2.setColor(fg);
            g2.drawString(scoreText, WIDTH - 95, 40);
        }

        // Overlays for TITLE / PAUSED / GAME_OVER
        if (state == GameState.TITLE) {
            drawCenteredText(g2, "NO INTERNET — DINO RUNNER", 122, new Font(Font.MONOSPACED, Font.BOLD, 24), fg);
            drawCenteredText(g2, "Press SPACE or UP to Jump  ·  DOWN to Duck", 154, new Font(Font.SANS_SERIF, Font.PLAIN, 14), muted);
        } else if (state == GameState.PAUSED) {
            drawCenteredText(g2, "PAUSED", 136, new Font(Font.MONOSPACED, Font.BOLD, 26), fg);
            drawCenteredText(g2, "Press P or ESC to Resume", 164, new Font(Font.SANS_SERIF, Font.PLAIN, 14), muted);
        } else if (state == GameState.GAME_OVER) {
            drawCenteredText(g2, "G A M E   O V E R", 128, new Font(Font.MONOSPACED, Font.BOLD, 26), fg);
            drawCenteredText(g2, "Press SPACE or ENTER to Restart", 158, new Font(Font.SANS_SERIF, Font.PLAIN, 14), muted);
        }

        g2.dispose();
    }

    private void drawPixelMap(Graphics2D g2, String[] map, int x, int y, int scale, Color color) {
        g2.setColor(color);
        for (int row = 0; row < map.length; row++) {
            String line = map[row];
            for (int col = 0; col < line.length(); col++) {
                if (line.charAt(col) == '#') {
                    g2.fillRect(x + col * scale, y + row * scale, scale, scale);
                }
            }
        }
    }

    private void drawCenteredText(Graphics2D g2, String text, int y, Font font, Color color) {
        g2.setFont(font);
        g2.setColor(color);
        FontMetrics fm = g2.getFontMetrics();
        int x = (WIDTH - fm.stringWidth(text)) / 2;
        g2.drawString(text, x, y);
    }

    private static Color lerpColor(Color a, Color b, double t) {
        double clamped = Math.max(0.0, Math.min(1.0, t));
        int r = (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * clamped);
        int g = (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * clamped);
        int bl = (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * clamped);
        return new Color(r, g, bl);
    }

    private static Color withAlpha(Color c, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255)));
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    private void playTone(int freqHz, int durationMs, double volume) {
        if (muted) {
            return;
        }
        Thread audioThread = new Thread(() -> {
            try {
                float sampleRate = 22050f;
                AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
                try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
                    line.open(format);
                    line.start();
                    int samples = (int) (sampleRate * durationMs / 1000.0);
                    byte[] buffer = new byte[samples];
                    double period = sampleRate / freqHz;
                    for (int i = 0; i < samples; i++) {
                        double env = 1.0 - ((double) i / samples);
                        double square = ((i % period) < (period / 2.0)) ? 1.0 : -1.0;
                        buffer[i] = (byte) (square * env * volume * 127.0);
                    }
                    line.write(buffer, 0, buffer.length);
                    line.drain();
                }
            } catch (Exception ignored) {
                // Gracefully ignore audio unavailability on headless systems
            }
        }, "DinoAudio");
        audioThread.setDaemon(true);
        audioThread.start();
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();

        if (code == KeyEvent.VK_M) {
            muted = !muted;
            return;
        }

        if (code == KeyEvent.VK_P || code == KeyEvent.VK_ESCAPE) {
            if (state == GameState.PLAYING) {
                state = GameState.PAUSED;
            } else if (state == GameState.PAUSED) {
                lastTickNanos = System.nanoTime();
                state = GameState.PLAYING;
            }
            return;
        }

        if (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_UP || code == KeyEvent.VK_W) {
            jumpHeld = true;
            if (state == GameState.TITLE) {
                resetRun(true);
                jumpBufferTimer = 0.10;
            } else if (state == GameState.GAME_OVER) {
                resetRun(true);
            } else if (state == GameState.PLAYING) {
                jumpBufferTimer = 0.10;
            }
        } else if (code == KeyEvent.VK_ENTER && state != GameState.PLAYING) {
            resetRun(true);
        } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S) {
            duckHeld = true;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_UP || code == KeyEvent.VK_W) {
            jumpHeld = false;
        } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S) {
            duckHeld = false;
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {
        // Not used
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Dino Runner — Java Swing");
            DinoRunGame gamePanel = new DinoRunGame();
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            frame.add(gamePanel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            gamePanel.requestFocusInWindow();
        });
    }
}

