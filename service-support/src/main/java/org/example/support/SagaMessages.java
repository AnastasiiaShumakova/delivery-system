package org.example.support;

public interface SagaMessages {
    void enqueue(SagaMessage message);
    boolean accept(SagaMessage message);
}
