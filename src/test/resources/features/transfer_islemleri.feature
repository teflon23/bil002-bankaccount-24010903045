# Gereksinimler: R-4.1 – R-4.8, G-5
Feature: Hesaplar arası transfer
  Bir hesap sahibi olarak
  başka bir hesaba güvenli biçimde para gönderebilmek istiyorum
  ki para ya tamamen aktarılsın ya da hiç aktarılmasın.

  Scenario: İki aktif hesap arasında transfer yapılır
    Given "Ayşe" adına STANDARD türünde 1000 TL bakiyeli bir hesap açılmış
    And "Mehmet" adına PREMIUM türünde 200 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabından "Mehmet" hesabına 400 TL transfer edilmek istenir
    Then işlem başarıyla tamamlanmalı
    And "Ayşe" müşterisinin bakiyesi 600 TL olmalı
    And "Mehmet" müşterisinin bakiyesi 600 TL olmalı
    And "Ayşe" müşterisinin işlem geçmişinde 1 adet TRANSFER türünde SUCCESS kaydı bulunmalı
    And "Mehmet" müşterisinin işlem geçmişinde 1 adet TRANSFER türünde SUCCESS kaydı bulunmalı
    And bankadaki toplam para miktarı korunmalı

  Scenario: Bakiyenin tamamı transfer edilebilir
    Given "Ayşe" adına STANDARD türünde 1234.56 TL bakiyeli bir hesap açılmış
    And "Mehmet" adına STANDARD türünde 0 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabından "Mehmet" hesabına 1234.56 TL transfer edilmek istenir
    Then işlem başarıyla tamamlanmalı
    And "Ayşe" müşterisinin bakiyesi 0 TL olmalı

  Scenario: Yetersiz bakiyeyle transfer yapılamaz
    Given "Ayşe" adına STANDARD türünde 100 TL bakiyeli bir hesap açılmış
    And "Mehmet" adına STANDARD türünde 50 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabından "Mehmet" hesabına 100.01 TL transfer edilmek istenir
    Then işlem "yetersiz bakiye" gerekçesiyle reddedilmeli
    And "Ayşe" müşterisinin bakiyesi değişmemiş olmalı
    And "Mehmet" müşterisinin bakiyesi değişmemiş olmalı

  Scenario Outline: Transfer karar tablosu: kaynak <kaynak> → hedef <hedef>
    Given "Ayşe" adına <kaynak_bakiye> TL bakiyeli ve <kaynak> durumunda bir hesap bulunuyor
    And "Mehmet" adına 0 TL bakiyeli ve <hedef> durumunda bir hesap bulunuyor
    When "Ayşe" hesabından "Mehmet" hesabına 100 TL transfer edilmek istenir
    Then işlemin sonucu "<sonuç>" olmalı
    And bankadaki toplam para miktarı korunmalı

    Examples: Gereksinime uygun çalışan kurallar
      | kaynak | kaynak_bakiye | hedef  | sonuç                      |
      | ACTIVE | 500           | ACTIVE | başarılı                   |
      | FROZEN | 500           | ACTIVE | uygun olmayan hesap durumu |
      | CLOSED | 0             | ACTIVE | uygun olmayan hesap durumu |
      | FROZEN | 500           | FROZEN | uygun olmayan hesap durumu |

    @hata
    Examples: Hedef hesabın durumu kontrol edilmiyor (H-08, R-4.3)
      | kaynak | kaynak_bakiye | hedef  | sonuç                      |
      | ACTIVE | 500           | FROZEN | uygun olmayan hesap durumu |
      | ACTIVE | 500           | CLOSED | uygun olmayan hesap durumu |

  @hata
  Scenario: Bir hesaptan aynı hesaba transfer yapılamaz (H-09, R-4.4)
    Given "Ayşe" adına STANDARD türünde 1000 TL bakiyeli bir hesap açılmış
    When "Ayşe" kendi hesabına 100 TL transfer etmek ister
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli
    And "Ayşe" müşterisinin işlem geçmişinde 0 adet TRANSFER türünde SUCCESS kaydı bulunmalı

  Scenario: Olmayan hesaba transfer yapılamaz
    Given "Ayşe" adına STANDARD türünde 1000 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabından olmayan bir hesaba 100 TL transfer edilmek istenir
    Then işlem "hesap bulunamadı" gerekçesiyle reddedilmeli
    And "Ayşe" müşterisinin bakiyesi değişmemiş olmalı

  Scenario: Transfer günlük çekim limitine dahil edilmez
    Given "Ayşe" adına STANDARD türünde 20000 TL bakiyeli bir hesap açılmış
    And "Mehmet" adına STANDARD türünde 0 TL bakiyeli bir hesap açılmış
    And "Ayşe" hesabından "Mehmet" hesabına 12000 TL transfer edilmek istenir
    When "Ayşe" hesabından 5000 TL çekmek ister
    Then işlem başarıyla tamamlanmalı
    And "Ayşe" müşterisinin bakiyesi 3000 TL olmalı
