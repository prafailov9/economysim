package com.ntros;

public interface FineGrainedLifecycle extends Lifecycle {

  void pause();

  void resume();

  void setSpeed(double s);

  void unleash();
}
