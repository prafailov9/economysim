package com.ntros.clock;


import com.ntros.world.World;

public record SimulationLoopContext(TickingClock clock, World world) {}
