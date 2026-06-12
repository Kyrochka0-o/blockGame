package com.company;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

public class View {
    private Controller controller;
    private JLabel imageLabel;
    private JButton undoButton;
    private JFrame frame = new JFrame("snake");

    public void create(int width, int height) {
        frame.setSize(width, height);
        frame.setUndecorated(true);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setLayout(null);
        frame.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                controller.handleMouseClick(e.getX(), e.getY());
            }
        });
        frame.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                controller.handleMouseMotion(e.getX(), e.getY());
            }
        });

        undoButton = new JButton("Undo");
        undoButton.setBounds(10, height - 40, 80, 30); // Position at bottom left
        undoButton.setFocusable(false); // Prevent stealing focus
        undoButton.addActionListener(e -> controller.undo());
        frame.add(undoButton);

        imageLabel = new JLabel();
        imageLabel.setBounds(0, 0, width, height);
        frame.add(imageLabel);

        frame.setVisible(true);

    }

    public void updateWindow(int width, int height) {
        frame.setSize(width, height);
        imageLabel.setBounds(0, 0, width, height);
        undoButton.setBounds(10, height - 40, 80, 30); // Update position on resize
        frame.setLocationRelativeTo(null);
    }

    public void gameOver() {
        // Create a panel for the settings
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setPreferredSize(new Dimension(400, 300));

        JLabel titleLabel = new JLabel("Game Over!");
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(20)); // Spacer

        // Board Size Slider
        JLabel sizeLabel = new JLabel("Размер поля (3 - 20):");
        sizeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(sizeLabel);

        JSlider sizeSlider = new JSlider(JSlider.HORIZONTAL, 3, 20, 9); // Default 9
        sizeSlider.setMajorTickSpacing(1);
        sizeSlider.setPaintTicks(true);
        sizeSlider.setPaintLabels(true);
        panel.add(sizeSlider);
        panel.add(Box.createVerticalStrut(10));

        // Cell Size Slider
        JLabel scaleLabel = new JLabel("Размер клетки (30 - 100):");
        scaleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(scaleLabel);

        JSlider scaleSlider = new JSlider(JSlider.HORIZONTAL, 30, 100, 100); // Default 100
        scaleSlider.setMajorTickSpacing(10);
        scaleSlider.setPaintTicks(true);
        scaleSlider.setPaintLabels(true);
        panel.add(scaleSlider);
        panel.add(Box.createVerticalStrut(10));

        // Max Combo Slider
        JLabel comboLabel = new JLabel("Длина комбинации (4 - 10):");
        comboLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(comboLabel);

        JSlider comboSlider = new JSlider(JSlider.HORIZONTAL, 4, 10, 7); // Default 7
        comboSlider.setMajorTickSpacing(1);
        comboSlider.setPaintTicks(true);
        comboSlider.setPaintLabels(true);
        panel.add(comboSlider);

        Object[] options = { "Играть снова", "Выход" };
        int result = JOptionPane.showOptionDialog(frame, panel, "Настройки игры",
                JOptionPane.YES_NO_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, options, options[0]);

        if (result == JOptionPane.YES_OPTION) {
            int newSize = sizeSlider.getValue();
            int newScale = scaleSlider.getValue();
            int newCombo = comboSlider.getValue();
            controller.restartGame(newSize, newSize, newScale, newCombo);
        } else {
            System.exit(0);
        }
    }

    public void setImage(BufferedImage image) {
        imageLabel.setIcon(new ImageIcon(image));
    }

    public void setController(Controller controller) {
        this.controller = controller;
    }
}