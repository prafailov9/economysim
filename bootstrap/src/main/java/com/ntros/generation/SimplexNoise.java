package com.ntros.generation;

import java.util.Random;

/**
 * /// Yoinked from
 * [...](https://www.researchgate.net/publication/216813608_Simplex_noise_demystified)
 */
public final class SimplexNoise {

  // Gradients for 2D/3D (only first two components are used in 2D)
  private static final int[][] GRAD3 = {
    {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0},
    {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
    {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}
  };

  // Doubled permutation table to avoid index wrapping
  private final int[] perm = new int[512];

  public SimplexNoise(long seed) {
    int[] p = new int[256];

    for (int i = 0; i < 256; i++) {
      p[i] = i;
    }

    Random random = new Random(seed);

    // Fisher-Yates shuffle
    for (int i = 255; i > 0; i--) {
      int j = random.nextInt(i + 1);

      int tmp = p[i];
      p[i] = p[j];
      p[j] = tmp;
    }

    for (int i = 0; i < 512; i++) {
      perm[i] = p[i & 255];
    }
  }

  /** 2D Simplex Noise Returns values approximately in the range [-1, 1] */
  public float noise(int xin, int yin) {

    float n0, n1, n2;

    // Skew factors
    final float F2 = (float) (0.5f * (Math.sqrt(3.0f) - 1.0f));
    final float G2 = (float) ((3.0f - Math.sqrt(3.0f)) / 6.0f);

    // Skew input space
    double s = (xin + yin) * F2;

    int i = fastFloor(xin + s);
    int j = fastFloor(yin + s);

    // Unskew cell origin
    float t = (i + j) * G2;
    float X0 = i - t;
    float Y0 = j - t;

    // Distances from cell origin
    float x0 = xin - X0;
    float y0 = yin - Y0;

    // Determine simplex corner ordering
    int i1, j1;

    if (x0 > y0) {
      i1 = 1;
      j1 = 0;
    } else {
      i1 = 0;
      j1 = 1;
    }

    // Offsets for middle corner
    float x1 = x0 - i1 + G2;
    float y1 = y0 - j1 + G2;

    // Offsets for last corner
    float x2 = x0 - 1.0f + 2.0f * G2;
    float y2 = y0 - 1.0f + 2.0f * G2;

    // Hash gradient indices
    int ii = i & 255;
    int jj = j & 255;

    int gi0 = perm[ii + perm[jj]] % 12;
    int gi1 = perm[ii + i1 + perm[jj + j1]] % 12;
    int gi2 = perm[ii + 1 + perm[jj + 1]] % 12;

    // Contribution from first corner
    float t0 = 0.5f - x0 * x0 - y0 * y0;
    if (t0 < 0) {
      n0 = 0.0f;
    } else {
      t0 *= t0;
      n0 = (float) (t0 * t0 * dot(GRAD3[gi0], x0, y0));
    }

    // Contribution from second corner
    double t1 = 0.5 - x1 * x1 - y1 * y1;
    if (t1 < 0) {
      n1 = 0.0f;
    } else {
      t1 *= t1;
      n1 = (float) (t1 * t1 * dot(GRAD3[gi1], x1, y1));
    }

    // Contribution from third corner
    double t2 = 0.5 - x2 * x2 - y2 * y2;
    if (t2 < 0) {
      n2 = 0.0F;
    } else {
      t2 *= t2;
      n2 = (float) (t2 * t2 * dot(GRAD3[gi2], x2, y2));
    }

    // Scale result to roughly [-1, 1]
    return (float) (70.0 * (n0 + n1 + n2));
  }

  private static int fastFloor(double x) {
    return x > 0 ? (int) x : (int) x - 1;
  }

  private static double dot(int[] g, double x, double y) {
    return g[0] * x + g[1] * y;
  }
}
