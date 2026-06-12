package com.company;

import javax.print.DocFlavor;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.geom.Point2D;
import java.lang.reflect.Field;
import java.util.*;
import java.util.Stack;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Map;
import java.util.HashMap;

public class Controller {
    private int width = 9;
    private int height = 9;
    private int squareSize = 100;
    private int frameWidth;
    private int frameHeight;
    private static final int MAX_BRIGHTNESS = 255;
    private static final int MIN_BRIGHTNESS = 175;
    private int maxCombo = 7;
    private static final Color[] COLORS = {
            Color.BLUE,
            Color.RED,
            Color.CYAN,
            Color.MAGENTA,
            Color.GREEN,
            Color.YELLOW,
            Color.ORANGE
    };
    private static final int NEW_CIRCLES_AMOUNT = 3;
    private static final double FRAME_RATIO = 0.05;

    private Map<Point, Color> nextSpawns = new HashMap<>();
    private View view;
    private Graphics graphics;
    private Color[][] field;
    private Point selectedPoint;
    private boolean isGameOver = false;
    private int score = 0;
    private int highScore = 0;
    private java.util.prefs.Preferences prefs;

    // Undo state
    private Stack<GameState> history = new Stack<>();

    private static class GameState {
        Color[][] field;
        int score;
        Map<Point, Color> nextSpawns;

        GameState(Color[][] field, int score, Map<Point, Color> nextSpawns) {
            this.field = new Color[field.length][];
            for (int i = 0; i < field.length; i++) {
                this.field[i] = field[i].clone();
            }
            this.score = score;
            this.nextSpawns = new HashMap<>(nextSpawns);
        }
    }

    // Animation state
    private boolean isAnimating = false;
    private java.util.List<Point> animationPath;
    private int animationStep;
    private Point2D.Float animatedPosition;
    private Color animatedColor;
    private javax.swing.Timer animationTimer;
    private Point destinationPoint; // To store destination while animating

    public void start() {
        prefs = java.util.prefs.Preferences.userNodeForPackage(Controller.class);
        highScore = prefs.getInt("highScore", 0);
        updateFrameDimensions();
        view.create(frameWidth, frameHeight);
        resetGame();
    }

    private void updateFrameDimensions() {
        frameWidth = width * squareSize;
        frameHeight = height * squareSize;
    }

    public void restartGame(int newWidth, int newHeight, int newSquareSize, int newMaxCombo) {
        this.width = newWidth;
        this.height = newHeight;
        this.squareSize = newSquareSize;
        this.maxCombo = newMaxCombo;
        updateFrameDimensions();
        view.updateWindow(frameWidth, frameHeight);
        resetGame();
    }

    public void setView(View view) {
        this.view = view;
    }

    private Point2D.Float hoverPoint = null;

    public void handleMouseMotion(int mouseX, int mouseY) {
        if (isAnimating || isGameOver)
            return; // Block input

        int x = mouseX / squareSize;
        int y = mouseY / squareSize;

        if (x >= 0 && x < width && y >= 0 && y < height) {
            hoverPoint = new Point2D.Float(x, y);
        } else {
            hoverPoint = null;
        }
        render();
    }

    private void render() {
        BufferedImage image = new BufferedImage(frameWidth, frameHeight, BufferedImage.TYPE_INT_RGB);
        graphics = image.getGraphics();
        drawField();
        if (selectedPoint != null && hoverPoint != null) {
            drawHoverHighlight();
            drawPath();
        }
        drawCircles();
        drawPreview(); // Add preview rendering

        if (isAnimating && animatedPosition != null) {
            draw(createCircle(animatedColor), (int) animatedPosition.x, (int) animatedPosition.y, true); // Overloaded
                                                                                                         // draw for
                                                                                                         // float
        }

        drawSelected();
        view.setImage(image);
        if (isGameOver) {
            view.gameOver();
            resetGame();
        }
        drawScore();
        view.setImage(image);
    }

    private void drawScore() {
        graphics.setColor(new Color(0, 0, 0, 150)); // Semi-transparent black background
        graphics.fillRoundRect(10, 10, 140, 60, 20, 20); // Resize for 2 lines

        graphics.setColor(Color.WHITE);
        graphics.setFont(new Font("Arial", Font.BOLD, 18));
        graphics.drawString("Score: " + score, 20, 35);
        graphics.drawString("Best: " + highScore, 20, 58);
    }

    private void drawHoverHighlight() {
        int x = (int) hoverPoint.x;
        int y = (int) hoverPoint.y;

        if (field[x][y] == null) {
            graphics.setColor(new Color(0, 255, 255, 100)); // Semi-transparent Cyan
            graphics.fillRect(x * squareSize, y * squareSize, squareSize, squareSize);
        }
    }

    private void drawPath() {
        Point start = selectedPoint;
        Point end = new Point((int) hoverPoint.x, (int) hoverPoint.y);

        if (field[end.x][end.y] != null)
            return;

        java.util.List<Point> path = findPath(start, end);
        if (path != null) {
            graphics.setColor(Color.GRAY);
            for (Point p : path) {
                if (!p.equals(start) && !p.equals(end)) {
                    int x = p.x * squareSize + squareSize / 2 - 15;
                    int y = p.y * squareSize + squareSize / 2 - 15;
                    graphics.fillOval(x, y, 30, 30);
                }
            }
        }
    }

    private java.util.List<Point> findPath(Point start, Point end) {
        Color startColor = field[start.x][start.y];
        field[start.x][start.y] = null; // Temporarily clear start to allow pathing through it if needed, though BFS
                                        // starts there anyway

        Queue<Point> queue = new LinkedList<>();
        queue.add(start);

        Map<Point, Point> parents = new HashMap<>();
        parents.put(start, null);

        boolean found = false;

        while (!queue.isEmpty()) {
            Point current = queue.poll();
            if (current.equals(end)) {
                found = true;
                break;
            }

            for (Point neighbor : getNeighbors(current)) {
                if (!parents.containsKey(neighbor)) {
                    if (field[neighbor.x][neighbor.y] == null) {
                        parents.put(neighbor, current);
                        queue.add(neighbor);
                    }
                }
            }
            System.out.println(parents);
        }

        field[start.x][start.y] = startColor; // Restore start color

        if (found) {
            List<Point> points = reconstructPath(parents, end);
            return points;

        }
        return null;
    }

    private java.util.List<Point> getNeighbors(Point p) {
        java.util.List<Point> neighbors = new ArrayList<>();
        int[] dx = { -1, 1, 0, 0 };
        int[] dy = { 0, 0, -1, 1 };

        for (int i = 0; i < 4; i++) {
            int nx = p.x + dx[i];
            int ny = p.y + dy[i];

            if (nx >= 0 && nx < width && ny >= 0 && ny < height) {
                neighbors.add(new Point(nx, ny));
            }
        }
        return neighbors;
    }

    private java.util.List<Point> reconstructPath(Map<Point, Point> parents, Point end) {
        java.util.List<Point> path = new ArrayList<>();
        Point curr = end;
        while (curr != null) {
            path.add(0, curr);
            curr = parents.get(curr);
        }
        return path;
    }

    private void resetGame() {
        field = new Color[width][height];
        isGameOver = false;
        selectedPoint = null;
        score = 0;
        history.clear(); // Clear history on reset
        nextSpawns.clear();
        generateNextSpawns(NEW_CIRCLES_AMOUNT); // First batch
        spawnCircles(); // Spawn them immediately
        // Note: standard Lines 98 spawns balls at start. But we might want preview for
        // next turn? No, standard starts with balls.
        // My previous logic: spawnCircles did random.
        // New logic: spawnCircles uses nextSpawns.
        // So for restart, we generate a batch, spawn them, then generate NEXT batch for
        // preview.
        // Actually, if I call spawnCircles(), it should confusingly use nextSpawns.
        // Let's refine spawnCircles logic below.
        render();
    }

    private void drawSelected() {
        if (selectedPoint == null) {
            return;
        }
        draw(createFrame(), selectedPoint.x, selectedPoint.y);
    }

    private void drawCircles() {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (field[x][y] != null) {
                    draw(createCircle(field[x][y]), x, y);
                }
            }
        }
    }

    private void drawPreview() {
        for (Map.Entry<Point, Color> entry : nextSpawns.entrySet()) {
            Point p = entry.getKey();
            if (field[p.x][p.y] == null) {
                draw(createMiniCircle(entry.getValue()), p.x, p.y);
            }
        }
    }

    private void drawField() {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                draw(gradient(), x, y);
            }
        }
    }

    private void draw(BufferedImage image, int x, int y) {
        graphics.drawImage(image, x * squareSize, y * squareSize, null);
    }

    private void draw(BufferedImage image, int x, int y, boolean isPixelCoords) {
        if (isPixelCoords) {
            graphics.drawImage(image, x, y, null);
        } else {
            draw(image, x, y);
        }
    }

    private BufferedImage gradient() {
        BufferedImage square = new BufferedImage(
                squareSize,
                squareSize,
                BufferedImage.TYPE_INT_RGB);

        for (int x = 0; x < squareSize; x++) {
            for (int y = 0; y < squareSize; y++) {

                // float t = (float)(x + y) / (2f * (squareSize - 1));
                // int gray = (int)(minGray + t * (maxGray - minGray));
                // int rgb = (gray << 16) | (gray << 8) | gray;
                // square.setRGB(x, y, rgb);

                int maxColors = MAX_BRIGHTNESS - MIN_BRIGHTNESS + 1;
                int c = (x + y) / 2 * maxColors / squareSize + MIN_BRIGHTNESS;
                square.setRGB(x, y, new Color(c, c, c).getRGB());
            }
        }
        Graphics2D g2 = square.createGraphics();
        g2.setColor(Color.DARK_GRAY);
        g2.drawRect(0, 0, squareSize - 1, squareSize - 1);
        g2.dispose();

        return square;
    }

    private void generateNextSpawns(int count) {
        nextSpawns.clear();
        Stream.generate(() -> new Point(random(width), random(height)))
                .distinct()
                .filter(p -> field[p.x][p.y] == null)
                .limit(Math.min(count, getEmptyCellsAmount()))
                .forEach(p -> nextSpawns.put(p, getRandomColor()));
    }

    private void spawnCircles() {
        if (nextSpawns.isEmpty()) {
            generateNextSpawns(NEW_CIRCLES_AMOUNT);
        }

        // Place the pre-generated balls
        for (Map.Entry<Point, Color> entry : nextSpawns.entrySet()) {
            Point p = entry.getKey();
            Color c = entry.getValue();

            if (field[p.x][p.y] == null) {
                field[p.x][p.y] = c;
            } else {
                // If blocked, find new random spot
                Stream.generate(() -> new Point(random(width), random(height)))
                        .filter(newP -> field[newP.x][newP.y] == null)
                        .findFirst()
                        .ifPresent(newP -> field[newP.x][newP.y] = c);
            }
        }

        // Check for game over
        gameOver();

        // Prepare next batch
        generateNextSpawns(NEW_CIRCLES_AMOUNT);
    }

    private void gameOver() {
        int count = 0;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (field[x][y] != null) {
                    count++;
                }
            }
        }
        if (count >= width * height)
            isGameOver = true;
    }

    private boolean findCombo() {
        boolean found = false;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (field[x][y] != null) {
                    Set<Point> coordinates = plusCheck(x, y, field[x][y], new HashSet<>());
                    if (coordinates.size() >= maxCombo) {
                        score += coordinates.size();
                        if (score > highScore) {
                            highScore = score;
                            prefs.putInt("highScore", highScore);
                        }
                        deleteVisited(coordinates);
                        found = true;
                    }
                }
            }
        }
        return found;
    }

    private boolean inBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    private Set<Point> plusCheck(int x, int y, Color color, Set<Point> visited) {
        // если стартовая клетка невалидна или не того цвета — выходим
        if (visited.contains(new Point(x, y)))
            return new HashSet<>();
        if (!inBounds(x, y))
            return new HashSet<>();
        if (!Objects.equals(color, field[x][y]))
            return new HashSet<>();

        visited.add(new Point(x, y));

        visited.addAll(plusCheck(x - 1, y, color, visited));
        visited.addAll(plusCheck(x + 1, y, color, visited));
        visited.addAll(plusCheck(x, y - 1, color, visited));
        visited.addAll(plusCheck(x, y + 1, color, visited));

        return visited;
    }

    private void deleteVisited(Set<Point> coordinates) {
        for (Point point : coordinates) {
            field[point.x][point.y] = null;
        }
    }

    private int getEmptyCellsAmount() {
        return (int) Arrays.stream(field)
                .flatMap(Arrays::stream)
                .filter(Objects::isNull)
                .count();
        /*
         * int amount = 0;
         * 
         * for (int x = 0; x < width; x++) {
         * for (int y = 0; y < height; y++) {
         * if (field[x][y] == null) {
         * amount++;
         * }
         * }
         * }
         * return amount;
         * 
         */
    }

    private Color getRandomColor() {
        return COLORS[random(COLORS.length)];
    }

    private int random(int max) {
        return (int) (Math.random() * max);
    }

    public void handleMouseClick(int mouseX, int mouseY) {
        if (isAnimating || isGameOver)
            return; // Block input

        int x = mouseX / squareSize;
        int y = mouseY / squareSize;

        if (field[x][y] == null) {
            if (selectedPoint == null) {
                return;
            }
            if (!isPathExist(selectedPoint, new Point(x, y))) {
                return;
            }

            saveState(); // Save before move

            // Start animation
            Color color = field[selectedPoint.x][selectedPoint.y];
            field[selectedPoint.x][selectedPoint.y] = null; // Remove from start
            java.util.List<Point> path = findPath(selectedPoint, new Point(x, y));

            destinationPoint = new Point(x, y);
            selectedPoint = null;

            startAnimation(path, color);

        } else {
            Point point = new Point(x, y);
            if (point.equals(selectedPoint)) {
                selectedPoint = null;
            } else {
                selectedPoint = point;
                findCombo();
            }
        }

        render();
    }

    private void startAnimation(java.util.List<Point> path, Color color) {
        isAnimating = true;
        animationPath = path;
        animatedColor = color;
        animationStep = 0;

        Point start = path.get(0);
        animatedPosition = new Point2D.Float(start.x * squareSize, start.y * squareSize);

        if (animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }

        animationTimer = new javax.swing.Timer(16, e -> animateStep()); // ~60 FPS
        animationTimer.start();
    }

    private void animateStep() {
        if (animationPath == null || animationStep >= animationPath.size() - 1) {
            finishAnimation();
            return;
        }

        Point currentTarget = animationPath.get(animationStep + 1);
        float targetX = currentTarget.x * squareSize;
        float targetY = currentTarget.y * squareSize;

        float speed = 25f; // Pixels per frame

        float dx = targetX - animatedPosition.x;
        float dy = targetY - animatedPosition.y;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);

        if (distance < speed) {
            animatedPosition.x = targetX;
            animatedPosition.y = targetY;
            animationStep++;
        } else {
            float ratio = speed / distance;
            animatedPosition.x += dx * ratio;
            animatedPosition.y += dy * ratio;
        }

        render();
    }

    private void finishAnimation() {
        if (animationTimer != null) {
            animationTimer.stop();
        }
        isAnimating = false;

        // Place ball at destination
        field[destinationPoint.x][destinationPoint.y] = animatedColor;

        if (!findCombo()) {
            spawnCircles();
            findCombo();
        }

        render();
    }

    private boolean isPathExist(Point fromCords, Point toCords) {
        Color color = field[fromCords.x][fromCords.y];
        field[fromCords.x][fromCords.y] = null;
        Set<Point> points = plusCheck(fromCords.x, fromCords.y, null, new HashSet<>());
        field[fromCords.x][fromCords.y] = color;
        return points.contains(toCords);
    }

    private BufferedImage createFrame() {
        BufferedImage frameImage = new BufferedImage(squareSize, squareSize, BufferedImage.TYPE_INT_ARGB);
        Graphics graphics = frameImage.getGraphics();

        graphics.setColor(Color.YELLOW);
        for (int i = 0; i < squareSize * FRAME_RATIO; i++) {
            graphics.drawRect(i, i, squareSize - i * 2 - 1, squareSize - i * 2 - 1);
        }

        return frameImage;
    }

    private BufferedImage createCircle(Color color) {
        BufferedImage circleImage = new BufferedImage(squareSize, squareSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = (Graphics2D) circleImage.getGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int centerX = squareSize / 2;
        int centerY = squareSize / 2;
        int radius = (int) (squareSize / 2 * 0.8); // 80% size

        Point2D center = new Point2D.Float(centerX - radius * 0.2f, centerY - radius * 0.2f);
        float[] dist = { 0.0f, 1.0f };
        Color[] colors = { Color.WHITE, color };
        RadialGradientPaint p = new RadialGradientPaint(center, radius, dist, colors);

        graphics.setPaint(p);
        graphics.fillOval(centerX - radius, centerY - radius, radius * 2, radius * 2);

        return circleImage;
    }

    private BufferedImage createMiniCircle(Color color) {
        BufferedImage circleImage = new BufferedImage(squareSize, squareSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = (Graphics2D) circleImage.getGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int centerX = squareSize / 2;
        int centerY = squareSize / 2;
        int radius = (int) (squareSize / 2 * 0.25); // 25% size

        graphics.setColor(color);
        graphics.fillOval(centerX - radius, centerY - radius, radius * 2, radius * 2);

        return circleImage;
    }

    public void undo() {
        if (!history.isEmpty()) {
            GameState state = history.pop();
            this.field = state.field;
            this.score = state.score;
            this.nextSpawns = state.nextSpawns;
            this.selectedPoint = null; // Clear selection
            this.isGameOver = false; // In case we undo a game over
            render();
        }
    }

    private void saveState() {
        history.push(new GameState(field, score, nextSpawns));
    }
}
