package com.ntros.world.model;

import com.ntros.world.cell.BusinessType;
import java.util.ArrayList;
import java.util.List;

public class Business {
  private final int id;
  private BusinessType type;
  private int ownerId; // citizen who owns it
  private int buildingId; // where it operates
  private double balance;
  private final List<Integer> employeeIds = new ArrayList<>();

  Business(int id, BusinessType type, int ownerId, int buildingId, double balance) {
    this.id = id;
    this.type = type;
    this.ownerId = ownerId;
    this.buildingId = buildingId;
    this.balance = balance;
  }

  public int businessId() {
    return id;
  }

  public BusinessType getType() {
    return type;
  }

  public int getOwnerId() {
    return ownerId;
  }

  public int getBuildingId() {
    return buildingId;
  }

  public double getBalance() {
    return balance;
  }

  public List<Integer> getEmployeeIds() {
    return employeeIds;
  }
}
