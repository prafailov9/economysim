package com.ntros.sim.exec.publish;

public class LinkedQueue<E> implements Queue<E> {

  private Node<E> head;
  private Node<E> tail;
  private int size;

  @Override
  public void add(E value) {
    var n = new Node<>(value);
    if (isEmpty()) {
      head = tail = n;
    } else {
      head.next = n;
      head = n;
    }
    size++;
  }

  @Override
  public E remove() {
    if (isEmpty()) {
      return null;
    }
    E v = tail.value;
    tail = tail.next;
    if (tail == null) {
      head = null;
    }
    return v;
  }

  @Override
  public E peek() {
    if (isEmpty()) {
      return null;
    }
    return tail.value;
  }

  @Override
  public int size() {
    return size;
  }

  @Override
  public boolean isEmpty() {
    return size == 0;
  }

  private static final class Node<E> {
    E value;
    Node<E> next;

    Node(E v) {
      value = v;
    }
  }
}
