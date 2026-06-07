package com.ntros.world.model;

import com.ntros.world.cell.Zone;
import java.util.ArrayList;
import java.util.List;

public class Building {
  private final int id;
  private final int x, y;
  private Zone zone;
  private Integer businessId = null; // commercial: hosts a business
  private final List<Integer> residentIds = new ArrayList<>(); // residential: houses citizens

  Building(int id, int x, int y, Zone zone) {
    this.id = id;
    this.x = x;
    this.y = y;
    this.zone = zone;
  }

  public int getId() {
    return id;
  }

  public int getX() {
    return x;
  }

  public int getY() {
    return y;
  }

  public Zone getZone() {
    return zone;
  }

  public Integer getBusinessId() {
    return businessId;
  }

  public List<Integer> getResidentIds() {
    return residentIds;
  }
}
