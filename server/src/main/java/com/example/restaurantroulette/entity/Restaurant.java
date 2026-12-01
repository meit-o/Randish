package com.example.restaurantroulette.entity;

public record Restaurant(
    String id,
    String externalProvider,
    String externalId,
    String name,
    String area,
    String genre,
    int budgetMin,
    int budgetMax,
    double rating,
    int minutes,
    String address,
    String photoUrl,
    String note,
    Double latitude,
    Double longitude,
    RestaurantFacilities facilities,
    /** ホットペッパーグルメの店舗ページURL。HOTPEPPER由来で取得できた店だけ入る。 */
    String hotPepperShopUrl) {

  /**
   * 席・設備の情報を持たない提供元（Geoapify、DB保存分など）のための短い形。
   * 既存の呼び出しをそのまま動かすために残している。
   */
  public Restaurant(
      String id,
      String externalProvider,
      String externalId,
      String name,
      String area,
      String genre,
      int budgetMin,
      int budgetMax,
      double rating,
      int minutes,
      String address,
      String photoUrl,
      String note,
      Double latitude,
      Double longitude) {
    this(id, externalProvider, externalId, name, area, genre, budgetMin, budgetMax,
        rating, minutes, address, photoUrl, note, latitude, longitude, null, null);
  }

  /** 席・設備はあるが店舗ページURLを持たない呼び出しのための形。 */
  public Restaurant(
      String id,
      String externalProvider,
      String externalId,
      String name,
      String area,
      String genre,
      int budgetMin,
      int budgetMax,
      double rating,
      int minutes,
      String address,
      String photoUrl,
      String note,
      Double latitude,
      Double longitude,
      RestaurantFacilities facilities) {
    this(id, externalProvider, externalId, name, area, genre, budgetMin, budgetMax,
        rating, minutes, address, photoUrl, note, latitude, longitude, facilities, null);
  }

  /** DB保存分のように、店舗ページURLだけを持ち席・設備を持たない形。 */
  public Restaurant(
      String id,
      String externalProvider,
      String externalId,
      String name,
      String area,
      String genre,
      int budgetMin,
      int budgetMax,
      double rating,
      int minutes,
      String address,
      String photoUrl,
      String note,
      Double latitude,
      Double longitude,
      String hotPepperShopUrl) {
    this(id, externalProvider, externalId, name, area, genre, budgetMin, budgetMax,
        rating, minutes, address, photoUrl, note, latitude, longitude, null, hotPepperShopUrl);
  }
}
