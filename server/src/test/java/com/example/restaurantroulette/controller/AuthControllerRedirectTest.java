package com.example.restaurantroulette.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.restaurantroulette.service.AuthService;
import com.example.restaurantroulette.service.EmailRegistrationService;
import org.junit.jupiter.api.Test;
import com.example.restaurantroulette.dto.ApiDtos.MagicLinkRequest;
import org.mockito.Mockito;
import org.springframework.mock.web.MockHttpServletRequest;

class AuthControllerRedirectTest {
  private final AuthController controller = new AuthController(
      Mockito.mock(AuthService.class),
      Mockito.mock(EmailRegistrationService.class));

  @Test
  void allowsProductionWebCallbacks() {
    assertThat(controller.isAllowedOAuthAppRedirect("https://randish.jp/auth/callback")).isTrue();
    assertThat(controller.isAllowedOAuthAppRedirect("https://www.randish.jp/auth/callback")).isTrue();
  }

  @Test
  void keepsNativeAndLocalDevelopmentCallbacksAllowed() {
    assertThat(controller.isAllowedOAuthAppRedirect("randish://auth/callback")).isTrue();
    assertThat(controller.isAllowedOAuthAppRedirect("exp://10.0.0.12:8081/--/auth/callback")).isTrue();
    assertThat(controller.isAllowedOAuthAppRedirect("http://localhost:19006/auth/callback")).isTrue();
  }

  @Test
  void rejectsUntrustedWebCallbacks() {
    assertThat(controller.isAllowedOAuthAppRedirect("http://randish.jp/auth/callback")).isFalse();
    assertThat(controller.isAllowedOAuthAppRedirect("https://randish.jp.evil.example/auth/callback")).isFalse();
    assertThat(controller.isAllowedOAuthAppRedirect("https://randish.jp:8443/auth/callback")).isFalse();
    assertThat(controller.isAllowedOAuthAppRedirect("https://randish.jp/other/auth/callback")).isFalse();
  }

  @Test
  void rejectsDomainsThatOnlyLookLikePrivateAddresses() {
    assertThat(controller.isAllowedOAuthAppRedirect("https://10.evil.example/auth/callback")).isFalse();
    assertThat(controller.isAllowedOAuthAppRedirect("https://192.168.evil.example/x/auth/callback")).isFalse();
    assertThat(controller.isAllowedOAuthAppRedirect("http://172.16.evil.example/auth/callback")).isFalse();
    assertThat(controller.isAllowedOAuthAppRedirect("http://172.200.1.1/auth/callback")).isFalse();
    assertThat(controller.isAllowedOAuthAppRedirect("http://10.0.0.999/auth/callback")).isFalse();
    assertThat(controller.isAllowedOAuthAppRedirect("exp://evil.example/--/auth/callback")).isFalse();
    assertThat(controller.isAllowedOAuthAppRedirect("http://user@192.168.1.5/auth/callback")).isFalse();
  }

  @Test
  void keepsRealPrivateAddressesAllowedForDevelopment() {
    assertThat(controller.isAllowedOAuthAppRedirect("http://192.168.1.5:8081/auth/callback")).isTrue();
    assertThat(controller.isAllowedOAuthAppRedirect("http://172.16.0.4:8081/auth/callback")).isTrue();
  }

  @Test
  void productionModeDropsLanAndExpoCallbacks() {
    AuthController production = new AuthController(
        Mockito.mock(AuthService.class),
        Mockito.mock(EmailRegistrationService.class),
        false,
        "https://randish.jp");

    assertThat(production.isAllowedOAuthAppRedirect("exp://10.0.0.12:8081/--/auth/callback")).isFalse();
    assertThat(production.isAllowedOAuthAppRedirect("http://192.168.1.5:8081/auth/callback")).isFalse();
    assertThat(production.isAllowedOAuthAppRedirect("randish://auth/callback")).isTrue();
    assertThat(production.isAllowedOAuthAppRedirect("https://randish.jp/auth/callback")).isTrue();
  }

  @Test
  void bridgeLinkIgnoresForwardedHostAndUsesConfiguredBaseUrl() {
    AuthService authService = Mockito.mock(AuthService.class);
    AuthController production = new AuthController(
        authService,
        Mockito.mock(EmailRegistrationService.class),
        false,
        "https://randish.jp/");
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setServerName("randish-api.onrender.com");
    request.addHeader("Host", "randish-api.onrender.com");
    request.addHeader("X-Forwarded-Host", "evil.example");
    request.addHeader("X-Forwarded-Proto", "http");

    production.requestMagicLink(
        new MagicLinkRequest("user@example.com", null, "randish://auth/callback", false),
        request);

    Mockito.verify(authService).requestMagicLink(
        "user@example.com",
        "https://randish.jp/api/auth/oauth/callback?app_redirect=randish%3A%2F%2Fauth%2Fcallback",
        false);
  }
}
