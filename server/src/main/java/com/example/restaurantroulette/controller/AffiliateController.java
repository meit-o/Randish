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
    affiliateClickRepository.record(request);
    return ResponseEntity.noContent().build();
  }
}
