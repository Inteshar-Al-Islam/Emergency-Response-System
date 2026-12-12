package com.emergency.util;

import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.concurrent.Task;

/**
 * Executes blocking JDBC service calls off the JavaFX Application Thread.
 */
public final class AsyncTaskRunner {

    private AsyncTaskRunner() {
    }

    public static <T> void run(
            Supplier<T> work,
            Consumer<T> onSuccess,
            Consumer<Throwable> onError,
            Runnable onFinally) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() {
                return work.get();
            }
        };
        task.setOnSucceeded(event -> {
            try {
                if (onSuccess != null) {
                    onSuccess.accept(task.getValue());
                }
            } finally {
                if (onFinally != null) {
                    onFinally.run();
                }
            }
        });
        task.setOnFailed(event -> {
            try {
                if (onError != null) {
                    onError.accept(task.getException());
                }
            } finally {
                if (onFinally != null) {
                    onFinally.run();
                }
            }
        });
        Thread worker = new Thread(task, "ers-bg-worker");
        worker.setDaemon(true);
        worker.start();
    }

    public static void runVoid(
            Runnable work,
            Runnable onSuccess,
            Consumer<Throwable> onError,
            Runnable onFinally) {
        run(() -> {
            work.run();
            return null;
        }, ignored -> {
            if (onSuccess != null) {
                onSuccess.run();
            }
        }, onError, onFinally);
    }
}
