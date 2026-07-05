package com.ntros.world.grid;

import com.ntros.world.cell.Terrain;
import com.ntros.world.cell.Zone;

public class Matrix2D implements Matrix {

  private static final Terrain[] TERRAIN_VALUES = Terrain.values();
  private static final Zone[] ZONE_VALUES = Zone.values();

  private final int width, height;

  private final byte[] terrains;
  private final byte[] zones;
  private final float[] landValues;
  private final int[] buildings;
  private final float[] elevations;
  private final float[] rawElevations;

  public Matrix2D(int width, int height) {
    this.width = width;
    this.height = height;
    int n = width * height;

    terrains = new byte[n];
    zones = new byte[n];
    landValues = new float[n];
    buildings = new int[n];
    elevations = new float[n];
    rawElevations = new float[n];
    java.util.Arrays.fill(buildings, -1);
  }

  @Override
  public int getWidth() {
    return width;
  }

  @Override
  public int getHeight() {
    return height;
  }

  @Override
  public int idx(int x, int y) {
    return y * width + x;
  }

  @Override
  public boolean inBounds(int x, int y) {
    return x >= 0 && y >= 0 && x < width && y < height;
  }

  @Override
  public Terrain terrain(int x, int y) {
    return TERRAIN_VALUES[terrains[idx(x, y)]];
  }

  @Override
  public void setTerrain(int x, int y, Terrain t) {
    terrains[idx(x, y)] = (byte) t.ordinal();
  }

  @Override
  public float rawElevation(int x, int y) {
    return rawElevations[idx(x, y)];
  }

  @Override
  public float visualElevation(int x, int y) {
    return elevations[idx(x, y)];
  }

  @Override
  public void setRawElevation(int x, int y, float raw) {
    rawElevations[idx(x, y)] = raw;
  }

  @Override
  public void setVisualElevation(int x, int y, float height) {
    elevations[idx(x, y)] = height;
  }

  @Override
  public Zone zone(int x, int y) {
    return ZONE_VALUES[zones[idx(x, y)]];
  }

  @Override
  public void setZone(int x, int y, Zone z) {
    zones[idx(x, y)] = (byte) z.ordinal();
  }

  @Override
  public float landValue(int x, int y) {
    return landValues[idx(x, y)];
  }

  @Override
  public void setLandValue(int x, int y, float v) {
    landValues[idx(x, y)] = v;
  }

  @Override
  public int buildingId(int x, int y) {
    return buildings[idx(x, y)];
  }

  @Override
  public void setBuildingId(int x, int y, int id) {
    buildings[idx(x, y)] = id;
  }

  @Override
  public boolean hasBuilding(int x, int y) {
    return buildings[idx(x, y)] >= 0;
  }
}
