package com.ntros.sim;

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

  public WorldSimulation() {}

  @Override
  public void start() {}

  @Override
  public void start(long seed) {}

  @Override
  public void stop() {}
}
