package com.ntros.sim;

import com.ntros.clock.TickingClock;
import com.ntros.sim.exec.CancellationToken;
import com.ntros.sim.exec.Renderer;
import com.ntros.sim.exec.SimLoop;
import com.ntros.world.MatrixWorld;

/**
 *
 *
 * <pre>
 * Manages the entire simulation.Split between 2 independent execution cycles: logical world
 * state cycle(SimLoop) and rendering cycle.
 * Cycles are split, UI will consume a read-only snapshot of whatever the SimLoop has produces each tick.
 * Each cycle is managed by its owh thread.
 * </pre>
 */
public class WorldSimulation implements Simulation {

  private final MatrixWorld world;
  private final long seed;

  private final SimLoop simLoop;
  private final Renderer renderer;
  private final CancellationToken token = new CancellationToken();

  private Thread simThread;
  private Thread renderThread;
  private boolean started;

  public WorldSimulation(MatrixWorld world, TickingClock clock, long seed) {
    this.world = world;
    this.seed = seed;
    this.simLoop = new SimLoop(world, clock, token);
    this.renderer = new Renderer(world, token);
  }

  @Override
  public synchronized void start() {
    if (started) {
      return;
    }

    started = true;

    simThread = new Thread(simLoop, "sim-loop");
    renderThread = new Thread(renderer, "renderer");

    simThread.start();
    renderThread.start();
  }

  @Override
  public void start(long seed) {
    start();
  }

  @Override
  public void stop() {
    token.cancel();

    joinThread(simThread);
    joinThread(renderThread);
  }

  private void joinThread(Thread thread) {
    if (thread == null || thread == Thread.currentThread()) {
      return;
    }

    try {
      thread.join(2_000);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
