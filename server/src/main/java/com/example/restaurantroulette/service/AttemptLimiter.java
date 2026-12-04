package com.example.restaurantroulette.service;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.LongSupplier;

/**
 * 「同じ相手に対する試行」を一定時間あたりの回数で止める小さなカウンタ。
 *
 * <p>IPごとのレート制限は、プロキシの裏では接続元が全員同じに見えたり、逆に攻撃側が
 * IPを替えれば素通りしたりする。パスワードや認証コードの総当たりは「誰のアカウントに
 * 対してか」で数えないと止まらないので、メールアドレスや利用者IDをキーにして数える。
 *
 * <p>メモリ上だけで持つ。再起動で消えるが、守りたいのは短時間の連打なのでそれで足りる。
 */
public class AttemptLimiter {
  private static final int CLEANUP_THRESHOLD = 2_000;

  private final int maxAttempts;
  private final long windowMillis;
  private final LongSupplier clock;
  private final ConcurrentMap<String, Window> windows = new ConcurrentHashMap<>();

  public AttemptLimiter(int maxAttempts, Duration window) {
    this(maxAttempts, window, System::currentTimeMillis);
  }

  AttemptLimiter(int maxAttempts, Duration window, LongSupplier clock) {
    this.maxAttempts = Math.max(1, maxAttempts);
    this.windowMillis = Math.max(1L, window.toMillis());
    this.clock = clock;
  }

  /** 1回ぶんを数える。上限を超えていたら false。 */
  public boolean tryAcquire(String key) {
    long now = clock.getAsLong();
    if (windows.size() > CLEANUP_THRESHOLD) {
      windows.entrySet().removeIf(entry -> entry.getValue().isExpired(now, windowMillis));
    }
    return windows.computeIfAbsent(key, ignored -> new Window(now)).record(now, windowMillis, maxAttempts);
  }

  /** 正しく通ったあとに呼ぶ。本人が打ち間違えたぶんを持ち越さない。 */
  public void reset(String key) {
    windows.remove(key);
  }

  private static final class Window {
    private long startedAt;
    private int count;

    private Window(long startedAt) {
      this.startedAt = startedAt;
    }

    private synchronized boolean record(long now, long windowMillis, int maxAttempts) {
      if (now - startedAt >= windowMillis) {
        startedAt = now;
        count = 0;
      }
      count++;
      return count <= maxAttempts;
    }

    private synchronized boolean isExpired(long now, long windowMillis) {
      return now - startedAt >= windowMillis;
    }
  }
}
