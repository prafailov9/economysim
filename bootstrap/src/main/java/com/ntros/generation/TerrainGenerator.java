package com.ntros.generation;

import com.ntros.world.cell.Terrain;
import com.ntros.world.cell.encoding.TerrainModel;
import com.ntros.world.cell.encoding.TerrainModel.TerrainBand;
import com.ntros.world.cell.encoding.TerrainProfile;
import com.ntros.world.grid.Matrix;
import java.util.Arrays;
import java.util.Comparator;
import org.spongepowered.noise.module.source.Simplex;

public class TerrainGenerator {

  private final double zoomFactor;

  private final int width;
  private final int height;
  private final long seed;

  private final Simplex noise;
  private final TerrainProfile profile;

  public TerrainGenerator(GenerationSettings settings) {
    if (settings == null) {
      throw new IllegalArgumentException("missing gen settings");
    }
    if (settings.profile() == null) {
      throw new IllegalArgumentException("missing terrain profile");
    }

    var noiseSettings = settings.noiseSettings();
    if (noiseSettings == null) {
      throw new IllegalArgumentException("missing noise settings");
    }

    this.width = settings.width();
    this.height = settings.height();
    this.zoomFactor = settings.zoomFactor();
    this.seed = settings.seed();
    this.profile = settings.profile();

    noise = new Simplex();
    noise.setSeed(Long.hashCode(seed));
    noise.setFrequency(noiseSettings.frequency());
    noise.setOctaveCount(noiseSettings.octaves());
    noise.setPersistence(noiseSettings.persistence());
    noise.setLacunarity(noiseSettings.lacunarity());
    noise.setLatticeOrientation(noiseSettings.latticeOrientation());
  }

  public void generateTerrain(Matrix matrix, boolean printStats) {
    generateTerrain(matrix);
    if (printStats) {
      printElevationStats(matrix);
    }
  }

  private void generateTerrain(Matrix matrix) {
    ElevationSample[] samples = new ElevationSample[width * height];

    // First pass:
    // Sample every cell and keep its original matrix index.
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        int index = toIndex(x, y);

        double sampleX = x / zoomFactor;
        double sampleY = y / zoomFactor;

        double elevation = generateNoise(sampleX, sampleY);

        samples[index] = new ElevationSample(index, elevation);
      }
    }

    // Sort from lowest elevation to highest elevation.
    Arrays.sort(samples, Comparator.comparingDouble(ElevationSample::elevation));

    // Convert the profile percentages into sorted index ranges.
    TerrainBand[] bands = TerrainModel.createBands(profile, samples.length);

    // Second pass:
    // Assign each sorted range to the terrain specified by the profile.
    for (TerrainBand band : bands) {
      assignBand(matrix, samples, band);
    }
  }

  private void assignBand(Matrix matrix, ElevationSample[] samples, TerrainBand band) {
    Terrain terrain = band.terrain();

    for (int rank = band.startInclusive(); rank < band.endExclusive(); rank++) {
      ElevationSample sample = samples[rank];

      int x = toX(sample.index());
      int y = toY(sample.index());

      float visualElevation = TerrainModel.visualElevationForRank(rank, band);

      matrix.setVisualElevation(x, y, visualElevation);
      matrix.setTerrain(x, y, terrain);
    }
  }

  private double generateNoise(double xin, double yin) {
    return noise.get(xin, yin, 0.0);
  }

  private int toIndex(int x, int y) {
    return y * width + x;
  }

  private int toX(int index) {
    return index % width;
  }

  private int toY(int index) {
    return index / width;
  }

  private record ElevationSample(int index, double elevation) {}

  private void printElevationStats(Matrix matrix) {
    float min = Float.POSITIVE_INFINITY;
    float max = Float.NEGATIVE_INFINITY;

    int deepWater = 0;
    int shallowWater = 0;
    int sand = 0;
    int grass = 0;
    int forest = 0;
    int hill = 0;
    int mountain = 0;
    int snow = 0;

    for (int x = 0; x < width; x++) {
      for (int y = 0; y < height; y++) {
        float elevation = matrix.visualElevation(x, y);
        Terrain terrain = matrix.terrain(x, y);

        min = Math.min(min, elevation);
        max = Math.max(max, elevation);

        switch (terrain) {
          case DEEP_WATER -> deepWater++;
          case SHALLOW_WATER -> shallowWater++;
          case SAND -> sand++;
          case GRASS -> grass++;
          case FOREST -> forest++;
          case HILL -> hill++;
          case MOUNTAIN -> mountain++;
          case SNOW -> snow++;
        }
      }
    }

    int total = width * height;

    System.out.printf("Elevation range: %.4f to %.4f%n", min, max);
    System.out.printf("Deep water:    %.2f%%%n", deepWater * 100.0 / total);
    System.out.printf("Shallow water: %.2f%%%n", shallowWater * 100.0 / total);
    System.out.printf("Sand:          %.2f%%%n", sand * 100.0 / total);
    System.out.printf("Grass:         %.2f%%%n", grass * 100.0 / total);
    System.out.printf("Forest:        %.2f%%%n", forest * 100.0 / total);
    System.out.printf("Hill:          %.2f%%%n", hill * 100.0 / total);
    System.out.printf("Mountain:      %.2f%%%n", mountain * 100.0 / total);
    System.out.printf("Snow:          %.2f%%%n", snow * 100.0 / total);
  }
}
