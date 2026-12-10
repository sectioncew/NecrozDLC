package com.necrozd.client.util;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Measures server TPS by tracking time update packets.
 */
public final class TpsCounter {

    public static final TpsCounter INSTANCE = new TpsCounter();

    private final Deque<Long> times = new ArrayDeque<>();
    private double tps = 20.0D;
    private double avg1m = 20.0D;
    private double avg5m = 20.0D;

    private TpsCounter() {
    }

    public void reset() {
        synchronized (times) {
            times.clear();
            tps = 20.0D;
            avg1m = 20.0D;
            avg5m = 20.0D;
        }
    }

    public void onTimeUpdate(WorldTimeUpdateS2CPacket packet) {
        long now = System.currentTimeMillis();
        synchronized (times) {
            times.addLast(now);
            while (times.size() > 200) {
                times.removeFirst();
            }
            recalculate();
        }
    }

    private void recalculate() {
        if (times.size() < 2) return;
        long latest = times.getLast();
        double instantTps = 20.0D;

        long oldest1m = latest - 60_000L;
        long oldest5m = latest - 300_000L;
        int count1m = 0;
        int count5m = 0;
        long first1m = latest;
        long first5m = latest;

        for (Long t : times) {
            if (t >= oldest1m) {
                count1m++;
                if (t < first1m) first1m = t;
            }
            if (t >= oldest5m) {
                count5m++;
                if (t < first5m) first5m = t;
            }
        }

        if (count1m >= 2) {
            long span = latest - first1m;
            if (span > 0) {
                avg1m = Math.min(20.0D, (count1m - 1) * 1000.0D / span * 20.0D);
            }
        }
        if (count5m >= 2) {
            long span = latest - first5m;
            if (span > 0) {
                avg5m = Math.min(20.0D, (count5m - 1) * 1000.0D / span * 20.0D);
            }
        }

        Long[] arr = times.toArray(new Long[0]);
        if (arr.length >= 2) {
            long span = arr[arr.length - 1] - arr[arr.length - 2];
            if (span > 0) {
                instantTps = Math.min(20.0D, 1000.0D / span * 20.0D);
            }
        }
        tps = instantTps;
    }

    public double tps() {
        synchronized (times) { return tps; }
    }

    public double avg1m() {
        synchronized (times) { return avg1m; }
    }

    public double avg5m() {
        synchronized (times) { return avg5m; }
    }
}