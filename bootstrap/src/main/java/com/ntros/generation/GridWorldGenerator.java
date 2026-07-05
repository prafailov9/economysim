package com.ntros.generation;

import com.ntros.world.Matrix2dWorld;
import com.ntros.world.MatrixWorld;

/** Generates a 2D world with terrain, based off the given ruleset. */
public class GridWorldGenerator implements GridGenerator {

  private final double zoomFactor;

  private final int width;
  private final int height;
  private final long seed;
  private final TerrainGenerator generator;

  public GridWorldGenerator(GenerationSettings settings) {
    if (settings == null) {
      throw new IllegalArgumentException("missing gen settings");
    }
    if (settings.profile() == null) {
      throw new IllegalArgumentException("missing terrain profile");
    }

    this.width = settings.width();
    this.height = settings.height();
    this.zoomFactor = settings.zoomFactor();
    this.seed = settings.seed();

    generator = new TerrainGenerator(settings);
  }

  @Override
  public MatrixWorld generate() {
    var world = new Matrix2dWorld(width, height, seed);
    var matrix = world.matrix();

    generator.generateTerrain(matrix, true);

    return world;
  }
}
