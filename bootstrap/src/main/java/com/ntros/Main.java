package com.ntros;

import static org.spongepowered.noise.LatticeOrientation.XY_BEFORE_Z;

import com.ntros.clock.SimClock;
import com.ntros.clock.TickingClock;
import com.ntros.generation.GenerationSettings;
import com.ntros.generation.GridWorldGenerator;
import com.ntros.generation.NoiseSettings;
import com.ntros.sim.WorldSimulation;
import com.ntros.world.MatrixWorld;
import com.ntros.world.cell.encoding.TerrainProfile;
import java.util.Random;

public class Main {
  public static void main(String[] args) {
    // init world
    int windowWidth = 3084;
    int windowHeight = 2160;
    long seed = new Random().nextLong();

    TerrainProfile profile = TerrainProfile.ofIslands();
    // controls the scale of each matrix cell. It's a divisor for each cell's x,y which creates a
    // slow-changing, smoother terrain. The higher the zoomFactor, the smoother the changes between
    // terrain types.
    double zoomFactor = 250.0f;

    NoiseSettings noiseSettings = new NoiseSettings(1.0, 4, 0.5, 2.0, XY_BEFORE_Z);
    GenerationSettings generationSettings =
        new GenerationSettings(windowWidth, windowHeight, seed, zoomFactor, noiseSettings, profile);

    MatrixWorld world = new GridWorldGenerator(generationSettings).generate();
    TickingClock clock = SimClock.ofDefaultTimeScale();
    var sim = new WorldSimulation(world, clock, seed);

    Runtime.getRuntime().addShutdownHook(new Thread(sim::stop));

    sim.start();
  }
}
