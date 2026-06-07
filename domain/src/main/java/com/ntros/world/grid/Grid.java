package com.ntros.world.grid;

import com.ntros.world.cell.Terrain;
import com.ntros.world.cell.Zone;

public interface Grid {


  int getWidth();
  int getHeight();

  int index(int x, int y);

  boolean inBounds(int x, int y);
  Terrain terrain(int x, int y);

  void setTerrain(int x, int y, Terrain t);

  Zone zone(int x, int y);
  void setZone(int x, int y, Zone z);

  float landValue(int x, int y);

  void setLandValue(int x, int y, float v);

  int buildingId(int x, int y);

  void setBuildingId(int x, int y, int id);

  boolean hasBuilding(int x, int y);

}
