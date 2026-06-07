package com.ntros.world.cell;

public class Cell {
  private final int x, y;
  private final Terrain terrain;
  private Zone zone;
  private double landValue = 0.0;
  private Integer occupancyId = null; // occupant building id, or null

  private Cell(int x, int y, Terrain terrain, Zone zone) {
    this.x = x;
    this.y = y;
    this.terrain = terrain;
    this.zone = zone;
  }

  public static Cell ofIndustrial(int x, int y) {
    return new Cell(x, y, Terrain.ASPHALT, Zone.INDUSTRIAL);
  }

  boolean buildable() {
    return false;
  }
}
