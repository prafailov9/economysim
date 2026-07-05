package com.ntros.generation;

import com.ntros.world.cell.encoding.TerrainProfile;

/** load from source if not blank, else use default */
public record GenerationSettings(
    int width, int height, long seed, double zoomFactor, NoiseSettings noiseSettings, TerrainProfile profile) {}
