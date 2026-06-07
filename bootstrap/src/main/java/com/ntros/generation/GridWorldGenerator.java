package com.ntros.generation;

import com.ntros.world.Grid2dWorld;
import com.ntros.world.GridWorld;
import com.ntros.world.cell.Terrain;
import com.ntros.world.grid.Grid;
import java.util.Random;

/** generates 2d world with terrain, based off given ruleset. */
public class GridWorldGenerator implements GridGenerator {

  private final int width;
  private final int height;
  private final long seed;
  private final Random rng;

  private final SimplexNoise terrainNoise;

  public GridWorldGenerator(int width, int height, long seed) {
    this.width = width;
    this.height = height;
    this.seed = seed;
    terrainNoise = new SimplexNoise(seed);
    this.rng = new Random(seed);
  }

  @Override
  public GridWorld generate() {
    var world = new Grid2dWorld(width, height, seed);
    var grid = world.grid();

    generateTerrain(grid);
    //    chooseCityCenter(grid);
    //    generateRoadNetwork(grid);
    //    assignZones(grid);
    //    calculateLandValues(grid);
    //    placeInitialBuildings(world);

    return world;
  }

  private void generateTerrain(Grid grid) {
    // Default is grass
    for (int x = 0; x < width; x++) {
      for (int y = 0; y < height; y++) {
        float elevation = terrainNoise.noise(x, y);
        Terrain terrainType = terrainFromHeight(elevation);

        grid.setTerrain(x, y, terrainType);
      }
    }
  }

  private Terrain terrainFromHeight(float height) {

    if (height < 0.10f) return Terrain.DEEP_WATER;
    if (height < 0.15f) return Terrain.SHALLOW_WATER;
    if (height < 0.70f) return Terrain.GRASS;
    if (height < 0.80f) return Terrain.FOREST;
    if (height < 0.90f) return Terrain.HILL;
    return Terrain.MOUNTAIN;
  }
}
