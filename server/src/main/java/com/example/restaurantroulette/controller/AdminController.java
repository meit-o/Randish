package com.example.restaurantroulette.controller;

import com.example.restaurantroulette.exception.UnauthorizedException;
import com.example.restaurantroulette.service.external.GeoapifyRestaurantProvider;
import com.example.restaurantroulette.service.external.GooglePlacesEnrichmentService;
import com.example.restaurantroulette.service.external.HotPepperRestaurantProvider;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
  private final HotPepperRestaurantProvider hotPepperRestaurantProvider;
  private final GeoapifyRestaurantProvider geoapifyRestaurantProvider;
  private final GooglePlacesEnrichmentService googlePlacesEnrichmentService;

  public AdminController(
      HotPepperRestaurantProvider hotPepperRestaurantProvider,
      GeoapifyRestaurantProvider geoapifyRestaurantProvider,
      GooglePlacesEnrichmentService googlePlacesEnrichmentService) {
    this.hotPepperRestaurantProvider = hotPepperRestaurantProvider;
    this.geoapifyRestaurantProvider = geoapifyRestaurantProvider;
    this.googlePlacesEnrichmentService = googlePlacesEnrichmentService;
  }

  @GetMapping("/api-usage")
  public Map<String, Object> apiUsage(
      @RequestHeader(value = "X-Randish-Admin-Password", required = false) String headerPassword) {
    // パスワードはヘッダーでだけ受け取る。URLに載せるとアクセスログや履歴に残る。
    String configured = adminPassword();
    String provided = headerPassword == null ? "" : headerPassword.trim();
    // 未設定のときは誰も通さない。既定のパスワードを持つと、設定し忘れた環境がそのまま開く。
    if (configured.isEmpty() || !MessageDigest.isEqual(
        configured.getBytes(StandardCharsets.UTF_8),
        provided.getBytes(StandardCharsets.UTF_8))) {
      throw new UnauthorizedException("Admin password is incorrect.");
    }
    return Map.of(
        "generatedAt", Instant.now().toString(),
        "providers", List.of(
            hotPepperRestaurantProvider.apiUsage(),
            geoapifyRestaurantProvider.apiUsage(),
            googlePlacesEnrichmentService.apiUsage()));
  }

  private String adminPassword() {
    return firstNonBlank(System.getProperty("RANDISH_ADMIN_PASSWORD"), System.getenv("RANDISH_ADMIN_PASSWORD"));
  }

  private String firstNonBlank(String first, String second) {
    if (first != null && !first.isBlank()) {
      return first.trim();
    }
    return second == null ? "" : second.trim();
  }
}
