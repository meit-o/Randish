package com.example.restaurantroulette.service;

import com.example.restaurantroulette.dto.ApiDtos.ReservationLinkResponse;
import com.example.restaurantroulette.entity.Restaurant;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 予約アフィリエイト導線の生成。
 *
 * v1 の対象はホットペッパー由来で店舗ページURLを持つ店舗だけ。
 * ASP（バリューコマース）のIDは環境変数で差し替え、未設定・無効のときは
 * 導線自体を返さない（クライアントは null の間ボタンが表示されない）。
 * リンク形式はASPの正式な指定が確認できたら設定側で合わせる前提で、
 * コードには sid/pid/vc_url の組み立てだけを持つ。
 */
@Service
public class ReservationAffiliateService {
  private final boolean enabled;
  private final String valueCommerceSid;
  private final String valueCommercePid;
  private final String referralBaseUrl;

  public ReservationAffiliateService(
      @Value("${randish.affiliate.reservation.enabled:false}") boolean enabled,
      @Value("${randish.affiliate.valuecommerce.sid:}") String valueCommerceSid,
      @Value("${randish.affiliate.valuecommerce.pid:}") String valueCommercePid,
      @Value("${randish.affiliate.valuecommerce.referral-base-url:https://ck.jp.ap.valuecommerce.com/servlet/referral}")
          String referralBaseUrl) {
    this.enabled = enabled;
    this.valueCommerceSid = trimToEmpty(valueCommerceSid);
    this.valueCommercePid = trimToEmpty(valueCommercePid);
    this.referralBaseUrl = trimToEmpty(referralBaseUrl);
  }

  /** 導線を返せる状態かどうか。未設定の間は常に false。 */
  public boolean isConfigured() {
    return enabled && !valueCommerceSid.isEmpty() && !valueCommercePid.isEmpty()
        && !referralBaseUrl.isEmpty();
  }

  /**
   * 店舗に対する予約導線を組み立てる。対象外・未設定・URL不正のときは null。
   * Premium かどうかはここでは見ない（表示側の責務）。
   */
  public ReservationLinkResponse buildReservationLink(Restaurant restaurant) {
    if (!isConfigured() || restaurant == null) {
      return null;
    }
    if (!"HOTPEPPER".equalsIgnoreCase(restaurant.externalProvider())) {
      return null;
    }
    String shopUrl = restaurant.hotPepperShopUrl();
    if (!isValidHotPepperShopUrl(shopUrl)) {
      return null;
    }
    String url = referralBaseUrl
        + "?sid=" + encode(valueCommerceSid)
        + "&pid=" + encode(valueCommercePid)
        + "&vc_url=" + encode(shopUrl.trim());
    return new ReservationLinkResponse(url, "HOTPEPPER", "AD");
  }

  /** https かつ hotpepper.jp 配下のURLだけを通す。 */
  public static boolean isValidHotPepperShopUrl(String url) {
    if (url == null || url.isBlank()) {
      return false;
    }
    try {
      URI uri = URI.create(url.trim());
      String host = uri.getHost();
      return "https".equalsIgnoreCase(uri.getScheme()) && host != null
          && (host.equals("hotpepper.jp") || host.endsWith(".hotpepper.jp"));
    } catch (IllegalArgumentException exception) {
      return false;
    }
  }

  private static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  private static String trimToEmpty(String value) {
    return value == null ? "" : value.trim();
  }
}
