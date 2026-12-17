# Performans ve Eşzamanlılık Testi (Apache JMeter 5.6.3)

Test planı: `bankaccount-yuk-testi.jmx`. Thread group'lar **sırayla** çalışır (`serialize_threadgroups=true`).

| Thread group | İçerik |
|---|---|
| 00 Hazırlık (setUp) | 1 yük hesabı (STANDARD, 0 TL) + 2 transfer hesabı (PREMIUM, 10.000 TL) açılır; sayaçlar sıfırlanır |
| 01 Senaryo | `${KULLANICI}`=50 kullanıcı, `${SURE}`=60 sn, rampa 10 sn: aynı hesaba **10 TL deposit** + **GET bakiye**, 200 ms düşünme süresi |
| 02 Senaryo | `${TRANSFER_KULLANICI}`=20 kullanıcı × `${TRANSFER_DONGU}`=25 döngü: A→B ve B→A **1 TL transfer** |
| 99 Doğrulama (tearDown) | JSR223 Assertion: yük hesabı bakiyesi = başarılı deposit sayısı × 10; A+B = 20.000 ve A = 10.000 − gönderilen + alınan. Özet `tutarlilik.txt` dosyasına yazılır |

Her başarılı (HTTP 200) istek bir `AtomicLong` sayacını artırır; böylece beklenen bakiye tahmin değil, gerçekten kabul edilmiş işlem sayısından hesaplanır.

## Çalıştırma

```bash
# Canlı servis (CANLI_SERVIS_REHBERI §4) — token komut satırından verilir, dosyaya yazılmaz
jmeter -n -t performans/bankaccount-yuk-testi.jmx -Jtoken=<TOKEN> \
  -l performans/sonuclar/canli-sonuclar.csv -e -o performans/sonuclar/canli-html-rapor
mv performans/sonuclar/tutarlilik.txt performans/sonuclar/canli-tutarlilik.txt

# Yerel (mvn spring-boot:run sonrası)
jmeter -n -t performans/bankaccount-yuk-testi.jmx -Jyerel=true -Jprotocol=http -Jhost=localhost -Jport=8080 \
  -l performans/sonuclar/yerel-sonuclar.csv -e -o performans/sonuclar/yerel-html-rapor
```

`-e -o` ile üretilen JMeter HTML panosu yüzlerce statik dosya içerdiği için repoya eklenmedi; CSV'den
`jmeter -g performans/sonuclar/canli-sonuclar.csv -o <klasör>` ile her an yeniden üretilebilir. Panonun ekran
görüntüleri `docs/img/jmeter-canli.png` ve `docs/img/jmeter.png` dosyalarındadır.

Ayarlanabilir property'ler: `kullanici`, `sure`, `rampa`, `dusunme`, `transferKullanici`, `transferDongu`, `sonucDizini`.
GUI'de açıldığında tüm değerler *Test Plan → User Defined Variables* altında görülür; *HTTP Header Manager*
`User-Agent: Mozilla/5.0` gönderir (canlı servisin bot filtresi için).

## Yerel koşu sonuçları (`sonuclar/yerel-*`) — 17.12.2026

> Bu sonuçlar **yerel** örneğe (localhost:8080, H2) karşıdır; değerlendirmeye esas canlı servis koşusu aşağıdadır.

| Örnekleyici | İstek | Hata % | Ort. (ms) | p90 (ms) | p95 (ms) | İstek/sn |
|---|---:|---:|---:|---:|---:|---:|
| POST deposit 10 TL | 6800 | 0,00 | 2,87 | 5 | 7 | 113,7 |
| GET bakiye | 6774 | 0,00 | 2,10 | 4 | 6 | 113,7 |
| POST transfer A → B | 500 | 0,00 | 1,65 | 2 | 3 | 103,4 |
| POST transfer B → A | 500 | 0,00 | 1,66 | 2 | 3 | 103,9 |
| **Toplam** | 14580 | 0,01 | 2,43 | 5 | 6 | 224,1 |

Toplamdaki tek hata, tutarlılık doğrulamasının bilinçli olarak başarısız olmasıdır:

```
TUTARLILIK-YATIRMA basarili=6800 beklenen=68000.00 gercek=43050.00 fark=24950.00
TUTARLILIK-TRANSFER A->B=500 B->A=500 A=10000.00 (beklenen 10000.00) B=10000.00 toplam=20000.00 (beklenen 20000.00)
```

**Yorum:**
- Yanıt süreleri çok düşük ve HTTP hata oranı %0'dır. Performans açısından bir darboğaz görülmedi.
- **Doğruluk** açısından ciddi bir hata var: 6800 yatırma işlemi 200 döndü, ancak hesaba bunların yalnızca
  4305'inin parası yansıdı. Kayıp **24.950 TL**, yani yaklaşık %36,7. Bu bir *kayıp güncelleme (lost update)*
  hatasıdır: oku–değiştir–yaz işlemi kilitsiz yapılıyor, iyimser kilitleme için `@Version` alanı yok (G-5, RAPOR H-15).
  Aynı hata `AccountServiceConcurrencyTest` (WB-40..42) ile birim düzeyinde de yeniden üretilmiştir.
- Bu koşudaki transfer senaryosunda tutarsızlık gözlenmedi. Hata zamanlamaya bağlıdır; WB-41'de
  çift yönlü transferlerle tutarsızlık yeniden üretilmiştir.

## Canlı servis sonuçları (`sonuclar/canli-*`) — 17.12.2026

`jmeter -n -t performans/bankaccount-yuk-testi.jmx -Jtoken=<TOKEN> ...` (varsayılan değerler: 50 kullanıcı × 60 sn, 20 × 25 transfer).
Çıktılardaki token `<TOKEN>` olarak maskelendi.

| Örnekleyici | İstek | Hata % | Ort. (ms) | p90 (ms) | p95 (ms) | İstek/sn |
|---|---:|---:|---:|---:|---:|---:|
| POST deposit 10 TL | 3808 | 0,00 | 165,3 | 175 | 187 | 63,6 |
| GET bakiye | 3781 | 0,00 | 159,3 | 170 | 179 | 63,8 |
| POST transfer A → B | 500 | 0,60 | 170,5 | 178 | 196 | 38,6 |
| POST transfer B → A | 500 | 0,80 | 160,2 | 173 | 180 | 39,1 |
| **Toplam** | 8595 | 0,10 | 162,8 | 173 | 182 | 113,6 |

```
TUTARLILIK-YATIRMA basarili=3808 beklenen=38080.00 gercek=34290.00 fark=3790.00
TUTARLILIK-TRANSFER A->B=497 B->A=496 A=10003.00 (beklenen 9999.00) B=9995.00 toplam=19998.00 (beklenen 20000.00)
```

**Yorum:**
- Yanıt süreleri dar bir aralıkta (min 145 ms, p95 182 ms) ve büyük kısmı ağ gecikmesi; belirgin bir darboğaz yok.
- **Yatırmada kayıp güncelleme:** 3.808 başarılı yatırmanın 379'u bakiyeye yansımadı, **3.790 TL kayıp** (H-15).
- **Transferde para yok oldu:** İki hesabın toplamı 20.000 → 19.998 TL. 7 transfer **HTTP 500** döndü;
  eşzamanlı güncelleme hatası istemciye sızdı. Bu tutarsızlık yerel koşuda görülmemişti, ilk kez canlıda ortaya çıktı.
