package com.ntros.sim.exec;

import com.ntros.world.MatrixWorld;
import com.ntros.world.cell.encoding.TerrainHeightEncoding;
import com.ntros.world.cell.Terrain;
import com.ntros.world.cell.encoding.TerrainModel;
import com.ntros.world.grid.Matrix;

import java.awt.BorderLayout;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferStrategy;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.locks.LockSupport;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

public class Renderer implements Runnable {

  private static final int DEFAULT_SCALE = 1;
  private static final int DEFAULT_TARGET_FPS = 60;

  private final MatrixWorld world;
  private final CancellationToken token;
  private final int scale;
  private final int targetFps;

  private JFrame frame;
  private Canvas canvas;
  private BufferedImage worldImage;

  public Renderer(MatrixWorld world, CancellationToken token) {
    this(world, token, DEFAULT_SCALE, DEFAULT_TARGET_FPS);
  }

  public Renderer(MatrixWorld world, CancellationToken token, int scale, int targetFps) {
    this.world = world;
    this.token = token;
    this.scale = Math.max(1, scale);
    this.targetFps = Math.max(1, targetFps);
  }

  @Override
  public void run() {
    try {
      createWindow();

      if (canvas == null || worldImage == null) {
        return;
      }

      final long frameNanos = 1_000_000_000L / targetFps;

      while (isRunning()) {
        long frameStart = System.nanoTime();

        drawWorldToImage(world.matrix());

        if (!isRunning()) {
          break;
        }

        drawImageToScreen();

        long elapsed = System.nanoTime() - frameStart;
        long remaining = frameNanos - elapsed;

        if (remaining > 0) {
          LockSupport.parkNanos(remaining);
        }
      }
    } finally {
      disposeWindow();
    }
  }

  private boolean isRunning() {
    return !token.isCancellationRequested() && frame != null && frame.isDisplayable();
  }

  private void createWindow() {
    CountDownLatch ready = new CountDownLatch(1);

    SwingUtilities.invokeLater(
        () -> {
          try {
            Matrix matrix = world.matrix();

            worldImage =
                new BufferedImage(
                    matrix.getWidth(), matrix.getHeight(), BufferedImage.TYPE_INT_RGB);

            canvas = new Canvas();
            canvas.setIgnoreRepaint(true);
            canvas.setPreferredSize(
                new Dimension(matrix.getWidth() * scale, matrix.getHeight() * scale));

            JButton stopButton = new JButton("Stop Simulation");
            JLabel statusLabel = new JLabel("Running");

            stopButton.addActionListener(
                e -> {
                  statusLabel.setText("Stopping...");
                  stopButton.setEnabled(false);
                  requestStop();
                });

            JPanel controlPanel = new JPanel();
            controlPanel.add(stopButton);
            controlPanel.add(statusLabel);

            frame = new JFrame("Ntros Simulation");
            frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            frame.setLayout(new BorderLayout());

            frame.add(canvas, BorderLayout.CENTER);
            frame.add(controlPanel, BorderLayout.SOUTH);

            frame.addWindowListener(
                new WindowAdapter() {
                  @Override
                  public void windowClosing(WindowEvent e) {
                    requestStop();
                  }

                  @Override
                  public void windowClosed(WindowEvent e) {
                    requestStop();
                  }
                });

            frame.addKeyListener(
                new KeyAdapter() {
                  @Override
                  public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                      requestStop();
                    }
                  }
                });

            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

            canvas.createBufferStrategy(2);
            canvas.requestFocus();
          } finally {
            ready.countDown();
          }
        });

    try {
      ready.await();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      token.cancel();
    }
  }

  private void requestStop() {
    token.cancel();

    JFrame currentFrame = frame;

    if (currentFrame == null) {
      return;
    }

    if (SwingUtilities.isEventDispatchThread()) {
      currentFrame.dispose();
    } else {
      SwingUtilities.invokeLater(currentFrame::dispose);
    }
  }

  private void drawWorldToImage(Matrix matrix) {
    int width = matrix.getWidth();
    int height = matrix.getHeight();

    int[] pixels = ((DataBufferInt) worldImage.getRaster().getDataBuffer()).getData();

    for (int y = 0; y < height; y++) {
      int row = y * width;

      for (int x = 0; x < width; x++) {
        Terrain terrain = matrix.terrain(x, y);
        float elevation = matrix.visualElevation(x, y);
        pixels[row + x] = colorForTerrain(terrain, elevation);
      }
    }
  }

  private void drawImageToScreen() {
    Canvas currentCanvas = canvas;

    if (currentCanvas == null || !currentCanvas.isDisplayable()) {
      return;
    }

    BufferStrategy bufferStrategy = currentCanvas.getBufferStrategy();

    if (bufferStrategy == null) {
      return;
    }

    try {
      do {
        do {
          if (!isRunning() || !currentCanvas.isDisplayable()) {
            return;
          }

          Graphics2D g = (Graphics2D) bufferStrategy.getDrawGraphics();

          try {
            int width = currentCanvas.getWidth();
            int height = currentCanvas.getHeight();

            g.setColor(Color.BLACK);
            g.fillRect(0, 0, width, height);

            g.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

            g.drawImage(worldImage, 0, 0, width, height, null);
          } finally {
            g.dispose();
          }
        } while (bufferStrategy.contentsRestored());

        if (!isRunning() || !currentCanvas.isDisplayable()) {
          return;
        }

        bufferStrategy.show();
        Toolkit.getDefaultToolkit().sync();
      } while (bufferStrategy.contentsLost());
    } catch (IllegalStateException ignored) {
      // The window/canvas was disposed while the renderer was drawing.
      // This is expected during shutdown.
      token.cancel();
    }
  }

  private int colorForTerrain(Terrain terrain, float elevation) {
    TerrainHeightEncoding encoding = TerrainModel.getEncoding(terrain);

    double amount = inverseLerp(encoding.minHeight(), encoding.maxHeight(), elevation);
    amount = smoothStep(amount);

    return gradient(encoding.darkColor(), encoding.lightColor(), amount);
  }

  private int gradient(int darkColor, int lightColor, double amount) {
    amount = clamp(amount);

    int r1 = (darkColor >> 16) & 0xFF;
    int g1 = (darkColor >> 8) & 0xFF;
    int b1 = darkColor & 0xFF;

    int r2 = (lightColor >> 16) & 0xFF;
    int g2 = (lightColor >> 8) & 0xFF;
    int b2 = lightColor & 0xFF;

    int r = (int) Math.round(lerp(r1, r2, amount));
    int g = (int) Math.round(lerp(g1, g2, amount));
    int b = (int) Math.round(lerp(b1, b2, amount));

    return (r << 16) | (g << 8) | b;
  }

  private double inverseLerp(double min, double max, double value) {
    if (max == min) {
      return 0.0;
    }

    return clamp((value - min) / (max - min));
  }

  private double smoothStep(double value) {
    value = clamp(value);
    return value * value * (3.0 - 2.0 * value);
  }

  private double lerp(double a, double b, double amount) {
    return a + (b - a) * amount;
  }

  private double clamp(double value) {
    if (value < 0.0) {
      return 0.0;
    }

    return Math.min(value, 1.0);
  }

  private void disposeWindow() {
    SwingUtilities.invokeLater(
        () -> {
          if (frame != null) {
            frame.dispose();
          }
        });
  }
}
