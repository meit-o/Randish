package com.example.restaurantroulette.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class AttemptLimiterTest {
  @Test
  void blocksAfterTheLimitAndOpensAgainWhenTheWindowPasses() {
    AtomicLong now = new AtomicLong(1_000);
    AttemptLimiter limiter = new AttemptLimiter(2, Duration.ofMinutes(10), now::get);

    assertThat(limiter.tryAcquire("a@example.com")).isTrue();
    assertThat(limiter.tryAcquire("a@example.com")).isTrue();
    assertThat(limiter.tryAcquire("a@example.com")).isFalse();
    assertThat(limiter.tryAcquire("b@example.com")).isTrue();

    now.addAndGet(Duration.ofMinutes(10).toMillis());
    assertThat(limiter.tryAcquire("a@example.com")).isTrue();
  }

  @Test
  void resetForgetsEarlierAttempts() {
    AttemptLimiter limiter = new AttemptLimiter(1, Duration.ofMinutes(10));

    assertThat(limiter.tryAcquire("a@example.com")).isTrue();
    limiter.reset("a@example.com");
    assertThat(limiter.tryAcquire("a@example.com")).isTrue();
  }
}
