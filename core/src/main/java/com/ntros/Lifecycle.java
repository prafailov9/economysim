package com.ntros;

public interface Lifecycle {

  void start();
  void awaitTermination() throws InterruptedException;

}
