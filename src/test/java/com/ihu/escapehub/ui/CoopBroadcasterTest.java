package com.ihu.escapehub.ui;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CoopBroadcasterTest {

    @Test
    void broadcastNotifiesOnlyListenersOfSameTeamAndPuzzle() {
        CoopBroadcaster broadcaster = new CoopBroadcaster();
        AtomicInteger team1Calls = new AtomicInteger();
        AtomicInteger team2Calls = new AtomicInteger();
        AtomicInteger otherPuzzleCalls = new AtomicInteger();

        broadcaster.register(1L, "C1", team1Calls::incrementAndGet);
        broadcaster.register(2L, "C1", team2Calls::incrementAndGet);
        broadcaster.register(1L, "C2", otherPuzzleCalls::incrementAndGet);

        broadcaster.broadcast(1L, "C1");

        assertEquals(1, team1Calls.get());
        assertEquals(0, team2Calls.get());
        assertEquals(0, otherPuzzleCalls.get());
    }

    @Test
    void unregisterStopsReceivingNotifications() {
        CoopBroadcaster broadcaster = new CoopBroadcaster();
        AtomicInteger calls = new AtomicInteger();

        Runnable unregister = broadcaster.register(1L, "C1", calls::incrementAndGet);
        broadcaster.broadcast(1L, "C1");
        assertEquals(1, calls.get());

        unregister.run();
        broadcaster.broadcast(1L, "C1");
        assertEquals(1, calls.get());
    }
}