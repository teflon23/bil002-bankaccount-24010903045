# TDD ile eklenen özellik: STANDARD → PREMIUM yükseltme (kurallar U-1 – U-7, docs/RAPOR.md Bölüm 4)
Feature: Hesap türü yükseltme
  Bir STANDARD hesap sahibi olarak
  yeterli bakiyem olduğunda hesabımı PREMIUM'a yükseltebilmek istiyorum
  ki daha yüksek limit ve faizden yararlanabileyim.

  Scenario Outline: Yükseltme kuralları (<açıklama>)
    Given "Ayşe" adına <bakiye> TL bakiyeli ve <durum> durumunda bir hesap bulunuyor
    When "Ayşe" hesabı PREMIUM türüne yükseltilmek istenir
    Then işlemin sonucu "<sonuç>" olmalı
    And "Ayşe" müşterisinin hesap türü <yeni_tür> olmalı
    And "Ayşe" müşterisinin bakiyesi değişmemiş olmalı

    Examples:
      | açıklama                     | durum  | bakiye  | sonuç                      | yeni_tür |
      | alt sınır tam 1000 TL        | ACTIVE | 1000    | başarılı                   | PREMIUM  |
      | sınırın hemen altı           | ACTIVE | 999.99  | yetersiz bakiye            | STANDARD |
      | dondurulmuş hesap            | FROZEN | 5000    | uygun olmayan hesap durumu | STANDARD |
      | kapatılmış hesap             | CLOSED | 0       | uygun olmayan hesap durumu | STANDARD |

  Scenario: PREMIUM hesap tekrar yükseltilemez
    Given "Ayşe" adına PREMIUM türünde 5000 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabı PREMIUM türüne yükseltilmek istenir
    Then işlem "uygun olmayan hesap durumu" gerekçesiyle reddedilmeli

  Scenario: Yükseltilen hesaba PREMIUM yatırma limiti uygulanır
    Given "Ayşe" adına STANDARD türünde 1500 TL bakiyeli bir hesap açılmış
    And "Ayşe" hesabı PREMIUM türüne yükseltilmek istenir
    When "Ayşe" hesabına 50000 TL yatırmak ister
    Then işlem başarıyla tamamlanmalı
    And "Ayşe" müşterisinin bakiyesi 51500 TL olmalı
