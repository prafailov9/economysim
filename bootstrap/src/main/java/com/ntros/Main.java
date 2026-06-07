package com.ntros;

import com.ntros.generation.GenerationSettings;
import com.ntros.sim.WorldSimulation;

public class Main {
  public static void main(String[] args) throws InterruptedException {
    System.out.println();
    // sim settings:
    // initial default speed: [1x...5x]
    // world generation strategy: given by user or default: reference image

    // blank source will use the default "adjacency relationships" generation strategy
    var generationSettings = new GenerationSettings(512, 512, "");



    var sim = new WorldSimulation();
    sim.start();

    sim.stop();
  }

}
