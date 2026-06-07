package com.ntros.world.model;

import com.ntros.IdSequencer;

public class Citizen {

  private final int citizenId;
  private String name;
  private int homeId;
  private int jobId;
  private long money;
  double need; // TODO: implement a NEEDS Profile

  public Citizen(String name, long money) {
    citizenId = IdSequencer.nextCitizenId();
    this.name = name;
    this.money = money;
  }

  public int citizenId() {
    return citizenId;
  }

  public int getCitizenId() {
    return citizenId;
  }

  public String getName() {
    return name;
  }

  public int getHomeId() {
    return homeId;
  }

  public int getJobId() {
    return jobId;
  }

  public long getMoney() {
    return money;
  }

  public double getNeed() {
    return need;
  }
}
