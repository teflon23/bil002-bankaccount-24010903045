# Gereksinimler: R-1.1 – R-1.7
Feature: Hesap açma
  Bir banka müşterisi olarak
  geçerli bilgilerimle yeni bir hesap açabilmek istiyorum
  ki para işlemlerimi yapabileyim.

  Scenario Outline: Geçerli bilgilerle hesap açılır (<açıklama>)
    When "<sahip>" adına "<tür>" türünde ve "<başlangıç>" başlangıç bakiyesiyle hesap açılmak istenir
    Then yeni hesap ACTIVE durumunda ve 10 haneli bir numarayla oluşturulmalı
    And yeni hesabın bakiyesi <beklenen> TL olmalı
    And yeni hesap için hiçbir işlem kaydı oluşturulmamalı

    Examples:
      | açıklama                        | sahip       | tür      | başlangıç | beklenen |
      | başlangıç bakiyeli STANDARD     | Ayşe Yılmaz | STANDARD | 1000      | 1000     |
      | sıfır bakiyeli PREMIUM (sınır)  | Mehmet Kaya | PREMIUM  | 0         | 0        |
      | başlangıç bakiyesi verilmemiş   | Zeynep Ak   | STANDARD | YOK       | 0        |

  Scenario Outline: Geçersiz bilgilerle hesap açılamaz (<açıklama>)
    When "<sahip>" adına "<tür>" türünde ve "<başlangıç>" başlangıç bakiyesiyle hesap açılmak istenir
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli

    Examples: Gereksinime uygun reddedilen girdiler
      | açıklama                  | sahip | tür      | başlangıç |
      | boş ad                    |       | STANDARD | 100       |
      | küçük harfli tür          | Ali   | standard | 100       |
      | tanımsız tür              | Ali   | GOLD     | 100       |
      | tür verilmemiş            | Ali   | YOK      | 100       |

    @hata
    Examples: Negatif başlangıç bakiyesi kabul ediliyor (H-01, R-1.4)
      | açıklama                  | sahip | tür      | başlangıç |
      | sınırın hemen altı        | Ali   | STANDARD | -0.01     |
      | belirgin negatif bakiye   | Ali   | PREMIUM  | -500      |

  Scenario: Yalnızca boşluklardan oluşan ad kabul edilmez
    When "   " adına "PREMIUM" türünde ve "100" başlangıç bakiyesiyle hesap açılmak istenir
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli

  Scenario: Art arda açılan hesapların numaraları benzersizdir
    When art arda 100 hesap açılır
    Then 100 hesabın numaralarının tamamı birbirinden farklı olmalı
