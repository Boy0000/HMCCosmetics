package com.hibiscusmc.hmccosmetics.util.scheduler;

@FunctionalInterface
public interface Cancellable {
    void cancel();
}
