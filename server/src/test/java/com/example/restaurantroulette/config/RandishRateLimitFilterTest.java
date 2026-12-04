package com.example.restaurantroulette.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RandishRateLimitFilterTest {
  @Test
  void ignoresForwardedForUnlessProxiesAreTrusted() {
    RandishRateLimitFilter filter = new RandishRateLimitFilter(true, 180, 20, 60, 0);

    assertThat(filter.clientAddress(request("10.0.0.1", "203.0.113.9"))).isEqualTo("10.0.0.1");
  }

  @Test
  void readsTheAddressAppendedByTheTrustedProxy() {
    RandishRateLimitFilter oneHop = new RandishRateLimitFilter(true, 180, 20, 60, 1);
    RandishRateLimitFilter twoHops = new RandishRateLimitFilter(true, 180, 20, 60, 2);

    // 左端は呼び出し側が自由に書ける。右から数えた位置だけを信じる。
    assertThat(oneHop.clientAddress(request("10.0.0.1", "1.1.1.1, 203.0.113.9"))).isEqualTo("203.0.113.9");
    assertThat(twoHops.clientAddress(request("10.0.0.1", "1.1.1.1, 203.0.113.9, 198.51.100.7")))
        .isEqualTo("203.0.113.9");
    assertThat(oneHop.clientAddress(request("10.0.0.1", null))).isEqualTo("10.0.0.1");
  }

  @Test
  void separateClientsBehindOneProxyGetSeparateBuckets() throws Exception {
    RandishRateLimitFilter filter = new RandishRateLimitFilter(true, 180, 2, 60, 1);

    assertThat(status(filter, "203.0.113.9")).isEqualTo(200);
    assertThat(status(filter, "203.0.113.9")).isEqualTo(200);
    assertThat(status(filter, "203.0.113.9")).isEqualTo(429);
    assertThat(status(filter, "198.51.100.7")).isEqualTo(200);
  }

  private int status(RandishRateLimitFilter filter, String forwardedFor) throws Exception {
    MockHttpServletRequest request = request("10.0.0.1", forwardedFor);
    request.setRequestURI("/api/auth/login");
    MockHttpServletResponse response = new MockHttpServletResponse();
    filter.doFilter(request, response, new MockFilterChain());
    return response.getStatus();
  }

  private MockHttpServletRequest request(String remoteAddress, String forwardedFor) {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr(remoteAddress);
    if (forwardedFor != null) {
      request.addHeader("X-Forwarded-For", forwardedFor);
    }
    return request;
  }
}
