# Gereksinimler: R-2.1 – R-2.7, §3, §6
Feature: Para yatırma
  Bir hesap sahibi olarak
  hesabıma limitler dahilinde para yatırabilmek istiyorum
  ki bakiyem doğru şekilde artsın.

  Scenario: Aktif hesaba geçerli tutar yatırılır
    Given "Ayşe" adına STANDARD türünde 1000 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabına 500 TL yatırmak ister
    Then işlem başarıyla tamamlanmalı
    And "Ayşe" müşterisinin bakiyesi 1500 TL olmalı
    And "Ayşe" müşterisinin işlem geçmişinde 1 adet DEPOSIT türünde SUCCESS kaydı bulunmalı

  Scenario Outline: Tek seferlik yatırma limiti hesap türüne göre uygulanır (<tür> / <tutar> TL)
    Given "Ayşe" adına <tür> türünde 0 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabına <tutar> TL yatırmak ister
    Then işlemin sonucu "<sonuç>" olmalı
    And "Ayşe" müşterisinin bakiyesi <son_bakiye> TL olmalı

    Examples:
      | tür      | tutar    | sonuç       | son_bakiye |
      | STANDARD | 0.01     | başarılı    | 0.01       |
      | STANDARD | 10000.00 | başarılı    | 10000.00   |
      | STANDARD | 10000.01 | limit aşımı | 0          |
      | PREMIUM  | 10000.01 | başarılı    | 10000.01   |
      | PREMIUM  | 50000.00 | başarılı    | 50000.00   |
      | PREMIUM  | 50000.01 | limit aşımı | 0          |

  Scenario Outline: Pozitif olmayan tutar yatırılamaz (<tutar> TL)
    Given "Ayşe" adına STANDARD türünde 100 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabına <tutar> TL yatırmak ister
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli
    And "Ayşe" müşterisinin bakiyesi değişmemiş olmalı

    Examples: Negatif tutarlar
      | tutar |
      | -0.01 |
      | -250  |

    @hata
    Examples: Sıfır tutar kabul ediliyor (H-03, R-2.2)
      | tutar |
      | 0     |

  Scenario: Dondurulmuş hesaba para yatırılamaz
    Given "Ayşe" adına PREMIUM türünde 750 TL bakiyeli ve dondurulmuş bir hesap bulunuyor
    When "Ayşe" hesabına 100 TL yatırmak ister
    Then işlem "uygun olmayan hesap durumu" gerekçesiyle reddedilmeli
    And "Ayşe" müşterisinin bakiyesi değişmemiş olmalı

  Scenario: Kapatılmış hesaba para yatırılamaz
    Given "Ayşe" adına STANDARD türünde kapatılmış bir hesap bulunuyor
    When "Ayşe" hesabına 100 TL yatırmak ister
    Then işlem "uygun olmayan hesap durumu" gerekçesiyle reddedilmeli

  Scenario: Olmayan hesaba para yatırılamaz
    When olmayan bir hesaba 100 TL yatırılmak istenir
    Then işlem "hesap bulunamadı" gerekçesiyle reddedilmeli

  @hata
  Scenario: Reddedilen yatırma denemesi FAILED olarak kayda geçer (H-13, R-2.7)
    Given "Ayşe" adına STANDARD türünde 100 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabına 20000 TL yatırmak ister
    Then işlem "limit aşımı" gerekçesiyle reddedilmeli
    And "Ayşe" müşterisinin işlem geçmişinde 1 adet DEPOSIT türünde FAILED kaydı bulunmalı
