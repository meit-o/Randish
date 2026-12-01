package com.example.restaurantroulette.repository;

import com.example.restaurantroulette.dto.ApiDtos.AffiliateClickEventRequest;
import java.sql.Timestamp;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * 予約アフィリエイト導線のタップ計測。
 * event_id を主キーにして、同じイベントの再送は黙って捨てる（計測はベストエフォート）。
 */
@Repository
public class AffiliateClickRepository {
  private final JdbcClient jdbcClient;

  public AffiliateClickRepository(JdbcClient jdbcClient) {
    this.jdbcClient = jdbcClient;
  }

  /** 記録できたら true、重複で捨てたら false。 */
  public boolean record(AffiliateClickEventRequest request) {
    try {
      jdbcClient.sql("""
          INSERT INTO affiliate_click_events (
            event_id, restaurant_id, external_provider, external_id, placement,
            destination_provider, plan_at_event, app_version, platform, occurred_at
          ) VALUES (
            :eventId, :restaurantId, :externalProvider, :externalId, :placement,
            :destinationProvider, :planAtEvent, :appVersion, :platform, :occurredAt
          )
          """)
          .param("eventId", request.eventId())
          .param("restaurantId", request.restaurantId())
          .param("externalProvider", request.externalProvider())
          .param("externalId", request.externalId())
          .param("placement", request.placement())
          .param("destinationProvider", request.destinationProvider())
          .param("planAtEvent", request.planAtEvent())
          .param("appVersion", request.appVersion())
          .param("platform", request.platform())
          .param("occurredAt", request.occurredAt() == null ? null : Timestamp.from(request.occurredAt()))
          .update();
      return true;
    } catch (DuplicateKeyException exception) {
      return false;
    }
  }
}
