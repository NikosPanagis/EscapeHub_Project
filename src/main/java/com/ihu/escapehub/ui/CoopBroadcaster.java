package com.ihu.escapehub.ui;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class CoopBroadcaster {

    private final Map<String, List<Runnable>> listeners = new ConcurrentHashMap<>();

    public Runnable register(Long teamId, String puzzleId, Runnable listener) {
        String key = teamId + "/" + puzzleId;
        listeners.computeIfAbsent(key, k -> new CopyOnWriteArrayList<>()).add(listener);
        return () -> listeners.computeIfPresent(key, (k, list) -> {
            list.remove(listener);
            return list.isEmpty() ? null : list;
        });
    }

    public void broadcast(Long teamId, String puzzleId) {
        List<Runnable> list = listeners.get(teamId + "/" + puzzleId);
        if (list != null) {
            list.forEach(Runnable::run);
        }
    }
}