package com.ntros.world.cell.encoding;

import static com.ntros.world.cell.Terrain.DEEP_WATER;
import static com.ntros.world.cell.Terrain.FOREST;
import static com.ntros.world.cell.Terrain.GRASS;
import static com.ntros.world.cell.Terrain.HILL;
import static com.ntros.world.cell.Terrain.MOUNTAIN;
import static com.ntros.world.cell.Terrain.SAND;
import static com.ntros.world.cell.Terrain.SHALLOW_WATER;
import static com.ntros.world.cell.Terrain.SNOW;

import com.ntros.world.cell.Terrain;
import java.util.Map;

public final class TerrainModel {
  private static final Terrain[] TERRAIN_ORDER = {
    DEEP_WATER, SHALLOW_WATER, SAND, GRASS, FOREST, HILL, MOUNTAIN, SNOW
  };

  private static final Map<Terrain, TerrainHeightEncoding> ENCODING_MAP =
      Map.of(
          DEEP_WATER, new TerrainHeightEncoding(-1.00f, -0.25f, 0x061225, 0x123A66),
          SHALLOW_WATER, new TerrainHeightEncoding(-0.25f, -0.08f, 0x176B9D, 0x58C7E8),
          SAND, new TerrainHeightEncoding(-0.08f, 0.02f, 0xC9B06A, 0xF2DFA3),
          GRASS, new TerrainHeightEncoding(0.02f, 0.35f, 0x2E7D32, 0x77C96A),
          FOREST, new TerrainHeightEncoding(0.35f, 0.60f, 0x123D23, 0x2F7D46),
          HILL, new TerrainHeightEncoding(0.60f, 0.78f, 0x3F5426, 0x7B7A3C),
          MOUNTAIN, new TerrainHeightEncoding(0.78f, 0.92f, 0x6E6E6E, 0xD0D0D0),
          SNOW, new TerrainHeightEncoding(0.92f, 1.00f, 0xDDE8F5, 0xFFFFFF));

  private TerrainModel() {}

  public static TerrainHeightEncoding getEncoding(Terrain terrain) {
    TerrainHeightEncoding encoding = ENCODING_MAP.get(terrain);

    if (encoding == null) {
      throw new IllegalArgumentException("Invalid terrain: " + terrain);
    }

    return encoding;
  }

  public static TerrainBand[] createBands(TerrainProfile profile, int totalCells) {
    if (profile == null) {
      throw new IllegalArgumentException("missing terrain profile");
    }

    if (totalCells <= 0) {
      throw new IllegalArgumentException("totalCells must be positive");
    }

    TerrainBand[] bands = new TerrainBand[TERRAIN_ORDER.length];

    int start = 0;
    double cumulativePercent = 0.0;

    for (int i = 0; i < TERRAIN_ORDER.length; i++) {
      Terrain terrain = TERRAIN_ORDER[i];

      cumulativePercent += profile.slice(terrain);

      int end =
          i == TERRAIN_ORDER.length - 1
              ? totalCells
              : (int) Math.round(totalCells * (cumulativePercent / 100.0));

      end = Math.max(start, Math.min(end, totalCells));

      bands[i] = new TerrainBand(terrain, start, end);
      start = end;
    }

    return bands;
  }

  public static float visualElevationForRank(int rank, TerrainBand band) {
    TerrainHeightEncoding encoding = getEncoding(band.terrain());

    int size = band.endExclusive() - band.startInclusive();

    if (size <= 1) {
      return encoding.minHeight();
    }

    double amount = (rank - band.startInclusive()) / (double) (size - 1);

    return (float) lerp(encoding.minHeight(), encoding.maxHeight(), amount);
  }

  private static double lerp(double a, double b, double amount) {
    return a + (b - a) * amount;
  }

  public record TerrainBand(Terrain terrain, int startInclusive, int endExclusive) {
    public TerrainBand {
      if (startInclusive < 0) {
        throw new IllegalArgumentException("startInclusive cannot be negative");
      }

      if (endExclusive < startInclusive) {
        throw new IllegalArgumentException("endExclusive cannot be before startInclusive");
      }
    }
  }
}
