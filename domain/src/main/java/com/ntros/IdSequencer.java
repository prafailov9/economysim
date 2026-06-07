package com.ntros;

import java.util.concurrent.atomic.AtomicInteger;

public final class IdSequencer {

  private static final AtomicInteger NEXT_CITIZEN_ID = new AtomicInteger(1);
  private static final AtomicInteger NEXT_BUILDING_ID = new AtomicInteger(1);

  public static int nextCitizenId() {
    return NEXT_CITIZEN_ID.getAndIncrement();
  }

  public static int nextBuildingId() {
    return NEXT_BUILDING_ID.getAndIncrement();
  }
}
