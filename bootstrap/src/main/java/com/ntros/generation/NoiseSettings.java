package com.ntros.generation;

import org.spongepowered.noise.LatticeOrientation;

/**
 * Record for generating the grid terrain
 */
public record NoiseSettings(
    // opposite of zoomFactor. It's multiplied by x, y. Lower freq creates smoother
    // changes. Kept intentionally at 1.0 so it doesn't affect the noise function
    // which lets the zoomFactor be the main and only scale control.
    double frequency,
    // Number of noise layers added together.
    // Each octave samples the same world position at a different scale:
    // later octaves use higher frequency and lower amplitude.
    // More octaves = more small detail on top of the broad terrain shape.
    // common default value is 4.
    int octaves,
    // Controls how much each later octave contributes.
    // Lower persistence = subtle fine details.
    // Higher persistence = stronger rough details.
    // 0.5 is a common default:
    //   octave 1 contributes 1.0
    //   octave 2 contributes 0.5
    //   octave 3 contributes 0.25
    //   octave 4 contributes 0.125
    double persistence,
    // Controls how much the frequency increases per octave.
    // Higher lacunarity = each octave becomes much more detailed/noisy.
    // Lower lacunarity = octaves stay closer together in scale.
    // 2.0 is a common default: each octave samples at twice the previous frequency.
    double lacunarity,
    LatticeOrientation latticeOrientation) {}
