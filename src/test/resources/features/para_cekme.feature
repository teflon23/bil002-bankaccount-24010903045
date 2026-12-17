# Gereksinimler: R-3.1 – R-3.8, §3 (günlük limit), G-6
Feature: Para çekme
  Bir hesap sahibi olarak
  bakiyem ve günlük limitim dahilinde para çekebilmek istiyorum
  ki ihtiyaç duyduğumda paramı kullanabileyim.

  Scenario: Aktif hesaptan geçerli tutar çekilir
    Given "Ayşe" adına STANDARD türünde 1000 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabından 300 TL çekmek ister
    Then işlem başarıyla tamamlanmalı
    And "Ayşe" müşterisinin bakiyesi 700 TL olmalı
    And "Ayşe" müşterisinin işlem geçmişinde 1 adet WITHDRAWAL türünde SUCCESS kaydı bulunmalı

  @hata
  Scenario: Bakiyenin tamamı çekilebilir (H-05, R-3.4)
    Given "Ayşe" adına STANDARD türünde 750 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabından 750 TL çekmek ister
    Then işlem başarıyla tamamlanmalı
    And "Ayşe" müşterisinin bakiyesi 0 TL olmalı

  Scenario: Bakiyeden fazla para çekilemez
    Given "Ayşe" adına STANDARD türünde 750 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabından 750.01 TL çekmek ister
    Then işlem "yetersiz bakiye" gerekçesiyle reddedilmeli
    And "Ayşe" müşterisinin bakiyesi değişmemiş olmalı

  Scenario Outline: Günlük çekim limiti hesap türüne göre uygulanır (<tür>: <önceki> + <tutar> TL)
    Given "Ayşe" adına <tür> türünde 30000 TL bakiyeli bir hesap açılmış
    And "Ayşe" hesabından bugün <önceki> TL çekilmiş
    When "Ayşe" hesabından <tutar> TL çekmek ister
    Then işlemin sonucu "<sonuç>" olmalı

    Examples: Gereksinime uygun çalışan sınırlar
      | tür      | önceki | tutar   | sonuç       |
      | STANDARD | 3000   | 2000    | başarılı    |
      | STANDARD | 5000   | 0.01    | limit aşımı |
      | PREMIUM  | 15000  | 4999.99 | başarılı    |
      | PREMIUM  | 15000  | 5000.01 | limit aşımı |

    @hata
    Examples: PREMIUM limitine tam eşit toplam reddediliyor (H-06, §3)
      | tür      | önceki | tutar   | sonuç       |
      | PREMIUM  | 15000  | 5000    | başarılı    |

  @hata
  Scenario: Günlük çekim limiti ertesi gün sıfırlanır (H-07, G-6)
    Given "Ayşe" adına STANDARD türünde 9000 TL bakiyeli bir hesap açılmış
    And "Ayşe" hesabından dün 5000 TL çekilmiş
    When "Ayşe" hesabından 100 TL çekmek ister
    Then işlem başarıyla tamamlanmalı

  @hata
  Scenario: Dondurulmuş hesaptan para çekilemez (H-04, R-3.3)
    Given "Ayşe" adına STANDARD türünde 500 TL bakiyeli ve dondurulmuş bir hesap bulunuyor
    When "Ayşe" hesabından 100 TL çekmek ister
    Then işlem "uygun olmayan hesap durumu" gerekçesiyle reddedilmeli
    And "Ayşe" müşterisinin bakiyesi değişmemiş olmalı

  Scenario: Pozitif olmayan tutar çekilemez
    Given "Ayşe" adına STANDARD türünde 500 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabından 0 TL çekmek ister
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli

  @hata
  Scenario: Reddedilen çekim denemesi FAILED olarak kayda geçer (H-13, R-3.8)
    Given "Ayşe" adına STANDARD türünde 100 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabından 500 TL çekmek ister
    Then işlem "yetersiz bakiye" gerekçesiyle reddedilmeli
    And "Ayşe" müşterisinin işlem geçmişinde 1 adet WITHDRAWAL türünde FAILED kaydı bulunmalı
