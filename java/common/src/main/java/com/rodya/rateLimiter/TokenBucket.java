package com.rodya.rateLimiter;

public class TokenBucket {
    long capacity;
    // 令牌每纳秒恢复，存在半个令牌的情况
    double tokensPerNano;
    double tokens;

    long lastRefillNanos;

    public TokenBucket(long capacity, double tokensPerSecond) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be greater than 0.");
        }
        if (!Double.isFinite(tokensPerSecond) || tokensPerSecond <= 0) {
            throw new IllegalArgumentException(
                    "tokensPerSecond must be greater than 0.");
        }

        this.capacity = capacity;
        this.tokensPerNano = tokensPerSecond / 1_000_000_000.0;
        this.tokens = capacity;
        this.lastRefillNanos = System.nanoTime();
    }

    public synchronized boolean tryAcquire() {
        long now = System.nanoTime();
        // 令牌被拿了之后再去计算恢复多少令牌，和滑动窗口的思路一样，到了再淘汰
        refill(now);

        if (tokens < 1.0) {
            return false;
        }

        tokens -= 1.0;
        return true;
    }

    private void refill(long now) {
        long elapsed = now - lastRefillNanos;

        if (elapsed <= 0) {
            return;
        }

        tokens = Math.min(
                capacity,
                tokens + elapsed * tokensPerNano);

        lastRefillNanos = now;
    }
}
