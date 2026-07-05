package com.ntros.world.cell.encoding;

import com.ntros.world.cell.Terrain;

public record TerrainProfile(
    float deepWaterSlice,
    float shallowWaterSlice,
    float sandSlice,
    float grassSlice,
    float forestSlice,
    float hillSlice,
    float mountainSlice,
    float snowSlice) {

  public TerrainProfile {
    validateSlice("deepWaterSlice", deepWaterSlice);
    validateSlice("shallowWaterSlice", shallowWaterSlice);
    validateSlice("sandSlice", sandSlice);
    validateSlice("grassSlice", grassSlice);
    validateSlice("forestSlice", forestSlice);
    validateSlice("hillSlice", hillSlice);
    validateSlice("mountainSlice", mountainSlice);
    validateSlice("snowSlice", snowSlice);

    float total =
        deepWaterSlice
            + shallowWaterSlice
            + sandSlice
            + grassSlice
            + forestSlice
            + hillSlice
            + mountainSlice
            + snowSlice;

    if (Math.abs(total - 100.0f) > 0.001f) {
      throw new IllegalArgumentException(
          "Terrain profile slices must add up to 100. Got: " + total);
    }
  }

  /** Balanced default: varied terrain without one type dominating too much. */
  public static TerrainProfile ofBalanced() {
    return new TerrainProfile(
        18.0f, // deep water
        10.0f, // shallow water
        6.0f, // sand
        34.0f, // grass
        18.0f, // forest
        9.0f, // hill
        4.0f, // mountain
        1.0f); // snow
  }

  /** Island-heavy world: lots of ocean, coastal terrain, and limited high land. */
  public static TerrainProfile ofIslands() {
    return new TerrainProfile(
        35.0f, // deep water
        13.5f, // shallow water
        10.0f, // sand
        30.0f, // grass
        5.0f, // forest
        5.0f, // hill
        1.0f, // mountain
        0.5f); // snow
  }

  /** Large central landmass style: mostly land, but still enough water for coasts. */
  public static TerrainProfile ofContinent() {
    return new TerrainProfile(
        12.0f, // deep water
        8.0f, // shallow water
        5.0f, // sand
        38.0f, // grass
        22.0f, // forest
        10.0f, // hill
        4.0f, // mountain
        1.0f); // snow
  }

  /** Mostly flat and usable land: good for settlement-heavy simulations. */
  public static TerrainProfile ofPlains() {
    return new TerrainProfile(
        6.0f, // deep water
        6.0f, // shallow water
        4.0f, // sand
        55.0f, // grass
        18.0f, // forest
        8.0f, // hill
        2.5f, // mountain
        0.5f); // snow
  }

  public static TerrainProfile ofSettlement() {
    return new TerrainProfile(
        3.0f, // deep water
        3.0f, // shallow water
        3.0f, // sand
        86.0f, // grass
        5.0f, // forest
        0.0f, // hill
        0.0f, // mountain
        0.0f); // snow
  }

  /** Dense forest world with some hills and very little desert/coast. */
  public static TerrainProfile ofForestland() {
    return new TerrainProfile(
        8.0f, // deep water
        7.0f, // shallow water
        3.0f, // sand
        25.0f, // grass
        42.0f, // forest
        10.0f, // hill
        4.0f, // mountain
        1.0f); // snow
  }

  /** Rough highland/mountainous world with less water and more elevation variety. */
  public static TerrainProfile ofHighlands() {
    return new TerrainProfile(
        5.0f, // deep water
        5.0f, // shallow water
        3.0f, // sand
        24.0f, // grass
        22.0f, // forest
        22.0f, // hill
        15.0f, // mountain
        4.0f); // snow
  }

  /** Archipelago-like distribution: lots of water, beaches, and scattered land. */
  public static TerrainProfile ofArchipelago() {
    return new TerrainProfile(
        42.0f, // deep water
        14.0f, // shallow water
        9.0f, // sand
        23.0f, // grass
        6.0f, // forest
        4.0f, // hill
        1.5f, // mountain
        0.5f); // snow
  }

  /**
   * River-lowland style distribution.
   *
   * <p>Important: this does not create the river shape by itself. It only keeps total water low, so
   * a later river-carving pass can place water as a narrow feature instead of a large ocean.
   */
  public static TerrainProfile ofRiverLowlands() {
    return new TerrainProfile(
        1.0f, // deep water
        4.0f, // shallow water
        5.0f, // sand / river banks
        50.0f, // grass
        25.0f, // forest
        10.0f, // hill
        4.0f, // mountain
        1.0f); // snow
  }

  /**
   * Dry inland landmass: low water, more sand and grass, fewer forests. Useful for
   * steppe/desert-edge maps.
   */
  public static TerrainProfile ofDrylands() {
    return new TerrainProfile(
        3.0f, // deep water
        4.0f, // shallow water
        18.0f, // sand
        42.0f, // grass
        8.0f, // forest
        16.0f, // hill
        8.0f, // mountain
        1.0f); // snow
  }

  public static TerrainProfile ofBuildableLandmass() {
    return new TerrainProfile(
        2.0f,  // deep water
        4.0f,  // shallow water
        2.0f,  // sand
        65.0f, // grass
        18.0f, // forest
        7.0f,  // hill
        1.5f,  // mountain
        0.5f); // snow
  }

  public float slice(Terrain terrain) {
    return switch (terrain) {
      case DEEP_WATER -> deepWaterSlice;
      case SHALLOW_WATER -> shallowWaterSlice;
      case SAND -> sandSlice;
      case GRASS -> grassSlice;
      case FOREST -> forestSlice;
      case HILL -> hillSlice;
      case MOUNTAIN -> mountainSlice;
      case SNOW -> snowSlice;
      default ->
          throw new IllegalArgumentException(String.format("Unsupported terrain: %s", terrain));
    };
  }

  private static void validateSlice(String name, float value) {
    if (value < 0.0f) {
      throw new IllegalArgumentException(name + " cannot be negative");
    }
  }
}
