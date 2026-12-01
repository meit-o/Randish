package com.example.restaurantroulette.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.restaurantroulette.dto.ApiDtos.ReservationLinkResponse;
import com.example.restaurantroulette.entity.Restaurant;
import org.junit.jupiter.api.Test;

class ReservationAffiliateServiceTest {
  private static final String SHOP_URL = "https://www.hotpepper.jp/strJ001234567/";

  private ReservationAffiliateService configuredService() {
    return new ReservationAffiliateService(
        true, "123456", "7890", "https://ck.jp.ap.valuecommerce.com/servlet/referral");
  }

  private Restaurant restaurant(String provider, String hotPepperShopUrl) {
    return new Restaurant(
        "hotpepper-J001234567", provider, "J001234567", "テスト食堂", "梅田", "居酒屋",
        2000, 4000, 0, 0, "大阪府大阪市北区梅田1-1", null, null, 34.7, 135.5,
        null, hotPepperShopUrl);
  }

  @Test
  void buildsAffiliateUrlForHotPepperShop() {
    ReservationLinkResponse link =
        configuredService().buildReservationLink(restaurant("HOTPEPPER", SHOP_URL));

    assertThat(link).isNotNull();
    assertThat(link.provider()).isEqualTo("HOTPEPPER");
    assertThat(link.disclosure()).isEqualTo("AD");
    assertThat(link.url()).startsWith(
        "https://ck.jp.ap.valuecommerce.com/servlet/referral?sid=123456&pid=7890&vc_url=");
    // 店舗URLは vc_url の値として一度だけエンコードされる
    assertThat(link.url()).contains("https%3A%2F%2Fwww.hotpepper.jp%2FstrJ001234567%2F");
    assertThat(link.url()).doesNotContain("%253A");
  }

  @Test
  void returnsNullWhenDisabled() {
    ReservationAffiliateService service = new ReservationAffiliateService(
        false, "123456", "7890", "https://ck.jp.ap.valuecommerce.com/servlet/referral");

    assertThat(service.buildReservationLink(restaurant("HOTPEPPER", SHOP_URL))).isNull();
  }

  @Test
  void returnsNullWhenAspIdsMissing() {
    ReservationAffiliateService service = new ReservationAffiliateService(
        true, "", "", "https://ck.jp.ap.valuecommerce.com/servlet/referral");

    assertThat(service.isConfigured()).isFalse();
    assertThat(service.buildReservationLink(restaurant("HOTPEPPER", SHOP_URL))).isNull();
  }

  @Test
  void returnsNullForNonHotPepperProviders() {
    assertThat(configuredService().buildReservationLink(restaurant("GOOGLE", SHOP_URL))).isNull();
    assertThat(configuredService().buildReservationLink(restaurant("RANDISH_SEED", null))).isNull();
  }

  @Test
  void returnsNullForMissingOrInvalidShopUrl() {
    assertThat(configuredService().buildReservationLink(restaurant("HOTPEPPER", null))).isNull();
    assertThat(configuredService().buildReservationLink(restaurant("HOTPEPPER", "  "))).isNull();
    // http は不可
    assertThat(configuredService().buildReservationLink(
        restaurant("HOTPEPPER", "http://www.hotpepper.jp/strJ001234567/"))).isNull();
    // hotpepper.jp 以外のホストは不可
    assertThat(configuredService().buildReservationLink(
        restaurant("HOTPEPPER", "https://example.com/strJ001234567/"))).isNull();
    assertThat(configuredService().buildReservationLink(
        restaurant("HOTPEPPER", "https://hotpepper.jp.evil.example/strJ1/"))).isNull();
  }
}
