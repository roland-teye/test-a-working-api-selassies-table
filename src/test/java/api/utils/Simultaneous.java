package api.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Supplier;

import io.restassured.response.Response;

public final class Simultaneous {

    private Simultaneous() {}

    public static List<Response> send(int times, Supplier<Response> request) {
        CyclicBarrier startLine = new CyclicBarrier(times);

        try (ExecutorService threads = Executors.newFixedThreadPool(times)) {
            List<Future<Response>> pending = new ArrayList<>();
            for (int i = 0; i < times; i++) {
                pending.add(threads.submit(() -> {
                    startLine.await();
                    return request.get();
                }));
            }

            List<Response> responses = new ArrayList<>();
            for (Future<Response> response : pending) {
                responses.add(response.get());
            }
            return responses;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while sending requests", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("A simultaneous request failed", e.getCause());
        }
    }
}