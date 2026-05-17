package com.csm.paas.interfaces.rest;

import com.csm.paas.infrastructure.k8s.service.K8sWatchService;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.client.Watch;
import io.fabric8.kubernetes.client.Watcher;
import io.fabric8.kubernetes.client.WatcherException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/v1/watch")
public class WatchController {

    private static final Logger log = LoggerFactory.getLogger(WatchController.class);
    private static final int MAX_WATCH_THREADS = 32;
    private static final int WATCH_QUEUE_CAPACITY = 64;

    private final K8sWatchService k8sWatchService;
    private final ExecutorService executor = new ThreadPoolExecutor(
            4, MAX_WATCH_THREADS, 60L, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(WATCH_QUEUE_CAPACITY),
            new ThreadPoolExecutor.CallerRunsPolicy()
    );
    private final ScheduledExecutorService heartbeatExecutor = java.util.concurrent.Executors.newSingleThreadScheduledExecutor();

    public WatchController(K8sWatchService k8sWatchService) {
        this.k8sWatchService = k8sWatchService;
    }

    @GetMapping(path = "/namespaces/{namespace}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter watchNamespace(@PathVariable String namespace) {
        SseEmitter emitter = new SseEmitter(3600000L);

        executor.execute(() -> {
            try {
                var heartbeatTask = heartbeatExecutor.scheduleAtFixedRate(() -> {
                    try {
                        emitter.send(SseEmitter.event().comment("ping"));
                    } catch (IOException e) {
                        emitter.completeWithError(e);
                    }
                }, 10, 10, TimeUnit.SECONDS);

                Watch podWatch = k8sWatchService.watchPods(namespace, new Watcher<Pod>() {
                    @Override
                    public void eventReceived(Action action, Pod pod) {
                        try {
                            String msg = String.format("{\"type\":\"pod\", \"action\":\"%s\", \"name\":\"%s\", \"phase\":\"%s\"}",
                                action.name(),
                                pod.getMetadata().getName(),
                                pod.getStatus() != null ? pod.getStatus().getPhase() : "Unknown");
                            emitter.send(SseEmitter.event().data(msg));
                        } catch (IOException e) {
                            emitter.completeWithError(e);
                        }
                    }

                    @Override
                    public void onClose(WatcherException cause) {
                        if (cause != null) {
                            log.error("Pod watch closed with error", cause);
                            emitter.completeWithError(cause);
                        } else {
                            emitter.complete();
                        }
                    }
                });

                Watch deployWatch = k8sWatchService.watchDeployments(namespace, new Watcher<Deployment>() {
                    @Override
                    public void eventReceived(Action action, Deployment dep) {
                        try {
                            String msg = String.format("{\"type\":\"deployment\", \"action\":\"%s\", \"name\":\"%s\"}", action.name(), dep.getMetadata().getName());
                            emitter.send(SseEmitter.event().data(msg));
                        } catch (IOException e) {
                            emitter.completeWithError(e);
                        }
                    }

                    @Override
                    public void onClose(WatcherException cause) {
                        if (cause != null) {
                            log.error("Deployment watch closed with error", cause);
                            emitter.completeWithError(cause);
                        }
                    }
                });

                emitter.onCompletion(() -> {
                    heartbeatTask.cancel(true);
                    podWatch.close();
                    deployWatch.close();
                });

                emitter.onTimeout(() -> {
                    heartbeatTask.cancel(true);
                    podWatch.close();
                    deployWatch.close();
                    emitter.complete();
                });

                emitter.onError((e) -> {
                    heartbeatTask.cancel(true);
                    podWatch.close();
                    deployWatch.close();
                });

            } catch (Exception e) {
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }
}
