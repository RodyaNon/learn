package com.rodya.rateLimiter;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Objects;

public class SlidingWindowRateLimiter {
    long windowTime;
    long[] timestamps;
    int head;
    int size;
    public SlidingWindowRateLimiter(int max,Duration windowTime) {
        if(max<=0) throw new IllegalArgumentException("max must be greater than 0");
        Objects.requireNonNull(windowTime, "window");
        if(windowTime.isZero() || windowTime.isNegative()) throw new IllegalArgumentException("windowTime must be greater than 0");
        this.timestamps = new long[max];
        this.windowTime = windowTime.toNanos();
    }

    public synchronized boolean tryAcquire() {
        long now = System.nanoTime();

        removeExpired(now);

        if (size == timestamps.length) {
            return false;
        }

        timestamps[index(size)] = now;
        size++;
        return true;
    }

    private void removeExpired(long now) {
        if (size == 0 || now - timestamps[head] < windowTime) {
            return;
        }

        // 维护逻辑数组下表，真实变换通过index映射，这样比较清楚
        int left = 0;
        int right = size;
        while (left < right) {
            int mid = left + (right - left) / 2;
            if (now - timestamps[index(mid)] >= windowTime) {
                left = mid + 1;
            }else {
                right = mid;
            }
        }
        head = index(left);
        size -= left;
    }

    private int index(int offset) {
        return (int) (((long) head + offset) % timestamps.length);
    }
}
