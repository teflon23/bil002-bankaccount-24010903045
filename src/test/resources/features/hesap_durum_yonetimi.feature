# Gereksinimler: §4.2 durum geçiş tablosu (11 satır), R-5.x, R-6.x, R-7.x
Feature: Hesap durum yönetimi
  Bir banka yetkilisi olarak
  hesapları dondurup çözebilmek ve kapatabilmek istiyorum
  ama müşterinin parası hiçbir geçişte kaybolmamalı.

  Scenario Outline: §4.2 satır <satır>: <durum> hesapta <olay> (bakiye <bakiye> TL)
    Given "Ayşe" adına <bakiye> TL bakiyeli ve <durum> durumunda bir hesap bulunuyor
    When "Ayşe" hesabı için "<olay>" işlemi istenir
    Then işlemin sonucu "<sonuç>" olmalı
    And "Ayşe" müşterisinin hesap durumu <yeni_durum> olmalı
    And "Ayşe" müşterisinin bakiyesi değişmemiş olmalı

    Examples: Gereksinime uygun çalışan geçişler
      | satır | durum  | bakiye | olay                | sonuç                      | yeni_durum |
      | 1     | ACTIVE | 300    | dondurma            | başarılı                   | FROZEN     |
      | 2     | ACTIVE | 300    | dondurmayı kaldırma | uygun olmayan hesap durumu | ACTIVE     |
      | 3     | ACTIVE | 0      | kapatma             | başarılı                   | CLOSED     |
      | 6     | FROZEN | 300    | dondurmayı kaldırma | başarılı                   | ACTIVE     |
      | 7     | FROZEN | 0      | kapatma             | başarılı                   | CLOSED     |
      | 9     | CLOSED | 0      | dondurma            | uygun olmayan hesap durumu | CLOSED     |
      | 10    | CLOSED | 0      | dondurmayı kaldırma | uygun olmayan hesap durumu | CLOSED     |
      | 11    | CLOSED | 0      | kapatma             | uygun olmayan hesap durumu | CLOSED     |

    @hata
    Examples: Gereksinime aykırı geçişler (H-10, H-11)
      | satır | durum  | bakiye | olay                | sonuç                      | yeni_durum |
      | 4     | ACTIVE | 300    | kapatma             | uygun olmayan hesap durumu | ACTIVE     |
      | 5     | FROZEN | 300    | dondurma            | uygun olmayan hesap durumu | FROZEN     |
      | 8     | FROZEN | 300    | kapatma             | uygun olmayan hesap durumu | FROZEN     |

  Scenario: Dondurulup çözülen hesapta bakiye korunur ve işlemler yeniden yapılabilir
    Given "Ayşe" adına STANDARD türünde 1000 TL bakiyeli ve dondurulmuş bir hesap bulunuyor
    And "Ayşe" hesabı için "dondurmayı kaldırma" işlemi istenir
    When "Ayşe" hesabına 1 TL yatırmak ister
    Then işlem başarıyla tamamlanmalı
    And "Ayşe" müşterisinin bakiyesi 1001 TL olmalı
