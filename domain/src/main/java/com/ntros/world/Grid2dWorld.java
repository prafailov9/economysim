package com.ntros.world;

import com.ntros.world.grid.Grid;
import com.ntros.world.grid.Grid2d;
import com.ntros.world.model.Building;
import com.ntros.world.model.Business;
import com.ntros.world.model.Citizen;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

public class Grid2dWorld implements GridWorld {

  private final Random rng;

  private final Grid grid;

  final Map<Integer, Building> buildings = new LinkedHashMap<>();
  final Map<Integer, Business> businesses = new LinkedHashMap<>();
  final Map<Integer, Citizen> citizens = new LinkedHashMap<>();

  public Grid2dWorld(int width, int height, long seed) {
    rng = new Random(seed);
    grid = new Grid2d(width, height);
  }

  @Override
  public String getWorldName() {
    return "";
  }

  @Override
  public Grid grid() {
    return grid;
  }
}
