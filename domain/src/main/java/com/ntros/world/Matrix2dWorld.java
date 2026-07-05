package com.ntros.world;

import com.ntros.world.grid.Matrix;
import com.ntros.world.grid.Matrix2D;
import com.ntros.world.model.Building;
import com.ntros.world.model.Business;
import com.ntros.world.model.Citizen;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

public class Matrix2dWorld implements MatrixWorld {

  private final Random rng;
  private final Matrix matrix;

  final Map<Integer, Building> buildings = new LinkedHashMap<>();
  final Map<Integer, Business> businesses = new LinkedHashMap<>();
  final Map<Integer, Citizen> citizens = new LinkedHashMap<>();

  public Matrix2dWorld(int width, int height, long seed) {
    rng = new Random(seed);
    matrix = new Matrix2D(width, height);
  }

  @Override
  public String getWorldName() {
    return "";
  }

  @Override
  public Matrix matrix() {
    return matrix;
  }
}
