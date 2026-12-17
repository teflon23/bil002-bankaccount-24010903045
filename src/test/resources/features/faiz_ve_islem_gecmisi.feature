# Gereksinimler: R-8.1 – R-8.5, R-9.1 – R-9.4
Feature: Faiz uygulama ve işlem geçmişi
  Bir hesap sahibi olarak
  hesabıma doğru aylık faizin işlenmesini ve tüm işlemlerimi sıralı görebilmek istiyorum
  ki hesabımı denetleyebileyim.

  Scenario Outline: Aylık faiz gereksinimdeki örnek tabloya göre hesaplanır (<tür>, <bakiye> TL)
    Given "Ayşe" adına <tür> türünde <bakiye> TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabına aylık faiz uygulanmak istenir
    Then işlem başarıyla tamamlanmalı
    And "Ayşe" hesabına uygulanan faiz tutarı <faiz> TL olmalı
    And "Ayşe" müşterisinin bakiyesi <yeni_bakiye> TL olmalı
    And "Ayşe" müşterisinin işlem geçmişinde 1 adet INTEREST türünde SUCCESS kaydı bulunmalı

    Examples: Tam sayı sonuç veren satırlar
      | tür      | bakiye   | faiz  | yeni_bakiye |
      | STANDARD | 12000.00 | 30.00 | 12030.00    |
      | STANDARD | 0.00     | 0.00  | 0.00        |

    @hata
    Examples: Kuruşlu sonuçlar kesiliyor, yuvarlanmıyor (H-12, R-8.3)
      | tür      | bakiye  | faiz  | yeni_bakiye |
      | STANDARD | 1000.00 | 2.50  | 1002.50     |
      | PREMIUM  | 1000.00 | 4.17  | 1004.17     |
      | PREMIUM  | 2500.50 | 10.42 | 2510.92     |

  Scenario: Dondurulmuş hesaba faiz uygulanmaz
    Given "Ayşe" adına PREMIUM türünde 1000 TL bakiyeli ve dondurulmuş bir hesap bulunuyor
    When "Ayşe" hesabına aylık faiz uygulanmak istenir
    Then işlem "uygun olmayan hesap durumu" gerekçesiyle reddedilmeli
    And "Ayşe" müşterisinin bakiyesi değişmemiş olmalı

  Scenario: İşlem geçmişi en yeni işlem başta olacak şekilde listelenir
    Given "Ayşe" adına STANDARD türünde 1000 TL bakiyeli bir hesap açılmış
    And "Ayşe" hesabına 100 TL yatırmak ister
    And "Ayşe" hesabından 50 TL çekmek ister
    And "Ayşe" hesabına 25 TL yatırmak ister
    When "Ayşe" işlem geçmişini sorgular
    Then işlem geçmişi en yeniden eskiye şu sırayla listelenmeli:
      | tür        | tutar | durum   |
      | DEPOSIT    | 25    | SUCCESS |
      | WITHDRAWAL | 50    | SUCCESS |
      | DEPOSIT    | 100   | SUCCESS |

  Scenario: Kapatılmış ve işlemsiz hesabın geçmişi boş liste olarak sorgulanabilir
    Given "Ayşe" adına PREMIUM türünde kapatılmış bir hesap bulunuyor
    When "Ayşe" işlem geçmişini sorgular
    Then işlem geçmişi boş bir liste olarak dönmeli

  Scenario: Olmayan hesabın işlem geçmişi sorgulanamaz
    When olmayan bir hesabın işlem geçmişi sorgulanır
    Then işlem "hesap bulunamadı" gerekçesiyle reddedilmeli
