package com.ntros.sim.exec.publish;

public interface Queue<E> {

  void add(E value);

  E remove();

  E peek();

  int size();

  boolean isEmpty();
}
