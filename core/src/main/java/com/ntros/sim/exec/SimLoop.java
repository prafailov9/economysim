package com.ntros.sim.exec;

import com.ntros.FineGrainedLifecycle;
import com.ntros.clock.SimulationLoopContext;
import com.ntros.clock.TickingClock;
import com.ntros.world.World;

public class SimLoop implements FineGrainedLifecycle, Runnable {
  /// Sim time constants
  private static final long NANOS_PER_TICK = 100_000_000L; // 10 ticks/sec @ 1×
  private static final int MAX_CATCHUP = 8;

  ///  sim control + fast-forward mechanics
  private volatile double speed = 1.0; // 0 = paused; <0 unused
  private volatile boolean maxSpeed = false; // true = unthrottled
  private volatile boolean running = true;

  private final Thread worker;
  private final World world;
  private final TickingClock clock;

  public SimLoop(SimulationLoopContext context) {
    if (context.world() == null || context.clock() == null) {
      throw new IllegalArgumentException(String.format("Invalid config: context=%s", context));
    }

    this.world = context.world();
    this.clock = context.clock();

    worker = new Thread(this, "simloop");
  }

  // TODO: add publishing mechanism
  @Override
  public void run() {
    long last = System.nanoTime();
    double accumulator = 0;

    while (running) {
      long now = System.nanoTime();

      if (maxSpeed) {
        // user has enabled max fast-forwarding:
        // ignore wall time
        // publish only a throttled view of the world, not every single update
        // run a fixed budget of ticks
        for (int i = 0; i < 1000 && running; i++) {
          // world.step(); update world
          clock.tick();
        }
        // publishSnapshotThrottled();           // don't snapshot every tick here
        last = now;
        continue;
      }

      if (speed > 0) {
        accumulator += (now - last) * speed;
        int steps = 0;
        while (accumulator >= NANOS_PER_TICK && steps < MAX_CATCHUP) {
          //          world.step();
          clock.tick();
          accumulator -= NANOS_PER_TICK;
          steps++;
        }

        if (steps == MAX_CATCHUP) {
          accumulator = 0;
        }
        // publishSnapshot()
      } else {
        accumulator = 0;
      }

      last = now;
      // sleep the thread for a short time so no busy spin
      if (!trySleep()) {
        running = false; // sleep failed, exit sim gracefully
      }
    }
  }

  /// Sim control
  @Override
  public void start() {
    worker.start();
  }

  @Override
  public void awaitTermination() throws InterruptedException {
    running = false;
    worker.join();
  }

  @Override
  public void pause() {
    speed = 0;
  }

  @Override
  public void resume() {
    speed = 1;
  }

  @Override
  public void setSpeed(double s) {
    maxSpeed = false;
    speed = s;
  }

  @Override
  public void unleash() {
    maxSpeed = true;
  }

  private boolean trySleep() {
    try {
      Thread.sleep(3);
      return true;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return false;
    }
  }
}
