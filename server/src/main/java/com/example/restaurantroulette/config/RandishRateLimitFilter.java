package com.example.restaurantroulette.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RandishRateLimitFilter extends OncePerRequestFilter {
  private final ConcurrentHashMap<String, RequestCounter> counters = new ConcurrentHashMap<>();
  private final boolean enabled;
  private final int apiLimit;
  private final int authLimit;
  private final int photoLimit;
  private final int trustedProxyHops;
  private volatile long lastCleanupWindow;

  RandishRateLimitFilter(boolean enabled, int apiLimit, int authLimit, int photoLimit) {
    this(enabled, apiLimit, authLimit, photoLimit, 0);
  }

  @Autowired
  public RandishRateLimitFilter(
      @Value("${randish.rate-limit.enabled:true}") boolean enabled,
      @Value("${randish.rate-limit.api-per-minute:180}") int apiLimit,
      @Value("${randish.rate-limit.auth-per-minute:20}") int authLimit,
      @Value("${randish.rate-limit.photo-per-minute:60}") int photoLimit,
      @Value("${randish.rate-limit.trusted-proxy-hops:0}") int trustedProxyHops) {
    this.trustedProxyHops = Math.max(0, trustedProxyHops);
    this.enabled = enabled;
    this.apiLimit = Math.max(1, apiLimit);
    this.authLimit = Math.max(1, authLimit);
    this.photoLimit = Math.max(1, photoLimit);
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    if (!enabled || !request.getRequestURI().startsWith("/api/")) {
      filterChain.doFilter(request, response);
      return;
    }

    String bucket = bucketFor(request.getRequestURI());
    int limit = limitFor(bucket);
    long window = System.currentTimeMillis() / 60_000L;
    cleanUpStaleCounters(window);
    String key = "%s|%s".formatted(clientAddress(request), bucket);
    if (!counters.computeIfAbsent(key, ignored -> new RequestCounter()).allow(window, limit)) {
      response.setStatus(429);
      response.setContentType(MediaType.APPLICATION_JSON_VALUE);
      response.getWriter().write("{\"code\":\"RATE_LIMITED\",\"message\":\"Too many requests.\",\"details\":[]}");
      return;
    }

    response.setHeader("X-Content-Type-Options", "nosniff");
    response.setHeader("Referrer-Policy", "no-referrer");
    filterChain.doFilter(request, response);
  }

  /**
   * 制限をかける単位になる、呼び出し元のアドレス。
   *
   * <p>ロードバランサーの裏では {@code getRemoteAddr()} がプロキシのアドレスになり、
   * 利用者全員が1つの枠を分け合ってしまう。1人が連打するだけで全員が止まる。
   * かといって {@code X-Forwarded-For} を無条件に信じると、呼び出し側がヘッダーを
   * 書き換えるだけで制限をすり抜けられる。
   *
   * <p>そこで「手前にいる信頼できるプロキシの段数」を設定でもらい、ヘッダーの右からその段数ぶん
   * 数えた位置を使う。右側は自分たちのプロキシが足した値なので、呼び出し側には偽れない。
   * 段数が 0（既定）のときはヘッダーを見ない。
   */
  String clientAddress(HttpServletRequest request) {
    if (trustedProxyHops > 0) {
      String forwardedFor = request.getHeader("X-Forwarded-For");
      if (forwardedFor != null && !forwardedFor.isBlank()) {
        String[] hops = forwardedFor.split(",");
        String candidate = hops[Math.max(0, hops.length - trustedProxyHops)].trim();
        if (!candidate.isEmpty() && candidate.length() <= 64) {
          return candidate;
        }
      }
    }
    return request.getRemoteAddr();
  }

  /** 古い分のカウンタを捨てる。アドレスごとに増える一方だとメモリを食い続ける。 */
  private void cleanUpStaleCounters(long window) {
    if (lastCleanupWindow == window) {
      return;
    }
    lastCleanupWindow = window;
    counters.entrySet().removeIf(entry -> entry.getValue().isStale(window));
  }

  private String bucketFor(String path) {
    if (path.startsWith("/api/auth/")) {
      return "auth";
    }
    if (path.startsWith("/api/google-places/photos")) {
      return "photo";
    }
    return "api";
  }

  private int limitFor(String bucket) {
    return switch (bucket) {
      case "auth" -> authLimit;
      case "photo" -> photoLimit;
      default -> apiLimit;
    };
  }

  private static class RequestCounter {
    private long window;
    private int count;

    synchronized boolean allow(long currentWindow, int limit) {
      if (window != currentWindow) {
        window = currentWindow;
        count = 0;
      }
      count++;
      return count <= limit;
    }

    synchronized boolean isStale(long currentWindow) {
      return window != currentWindow;
    }
  }
}
