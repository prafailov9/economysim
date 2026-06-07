package com.ntros.generation;

/**
 * load from source if not blank, else use default
 */
public record GenerationSettings(int width, int height, String referenceSource) {}
