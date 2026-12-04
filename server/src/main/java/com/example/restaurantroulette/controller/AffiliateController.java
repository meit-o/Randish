package com.example.restaurantroulette.controller;

import com.example.restaurantroulette.dto.ApiDtos.AffiliateClickEventRequest;
import com.example.restaurantroulette.exception.BadRequestException;
import com.example.restaurantroulette.repository.AffiliateClickRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 予約アフィリエイト導線のタップ計測を受け付ける。
 * 計測はベストエフォートで、成否がユーザー体験を妨げないよう常に 204 を返す
 * （入力が壊れている場合だけ 400）。
 */
@RestController
@RequestMapping("/api/affiliate")
public class AffiliateController {
  private final AffiliateClickRepository affiliateClickRepository;

  public AffiliateController(AffiliateClickRepository affiliateClickRepository) {
    this.affiliateClickRepository = affiliateClickRepository;
  }

  @PostMapping("/click-events")
  public ResponseEntity<Void> recordClick(@RequestBody AffiliateClickEventRequest request) {
    if (request == null || request.eventId() == null || request.eventId().isBlank()) {
      throw new BadRequestException("eventId is required.");
    }
    // 誰でも呼べる計測用の入口なので、列の長さを超える値や欠けた値はDBに届く前に断る。
    requireLength("eventId", request.eventId(), 64, true);
    requireLength("placement", request.placement(), 80, true);
    requireLength("destinationProvider", request.destinationProvider(), 80, true);
    requireLength("restaurantId", request.restaurantId(), 120, false);
    requireLength("externalProvider", request.externalProvider(), 80, false);
    requireLength("externalId", request.externalId(), 180, false);
    requireLength("planAtEvent", request.planAtEvent(), 40, false);
    requireLength("appVersion", request.appVersion(), 40, false);
    requireLength("platform", request.platform(), 40, false);
    affiliateClickRepository.record(request);
    return ResponseEntity.noContent().build();
  }

  private void requireLength(String field, String value, int maxLength, boolean required) {
    if (value == null || value.isBlank()) {
      if (required) {
        throw new BadRequestException(field + " is required.");
      }
      return;
    }
    if (value.length() > maxLength) {
      throw new BadRequestException(field + " must be " + maxLength + " characters or less.");
    }
  }
}
