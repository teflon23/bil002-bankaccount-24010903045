# Postman / Newman — BankAccount API kabul testleri

| Dosya | Açıklama |
|-------|----------|
| `bankaccount.postman_collection.json` | 7 klasör, 50 istek, her istekte `pm.test` doğrulamaları |
| `BIL002-Yerel.postman_environment.json` | `baseUrl = http://localhost:8080` |
| `BIL002-Canli.postman_environment.json` | `baseUrl = https://lab.mykucukkara.com/s/<TOKEN>` (token **commit edilmez**, içe aktardıktan sonra Postman'de doldurulur) |
| `sonuclar/` | Newman çıktıları (CLI metni, HTML ve JUnit XML) |

- Hesap numaraları `pm.environment.set("hesapNo", ...)` ile istekler arasında taşınır; her koşu kendi hesaplarını açar.
- Klasörler **sırayla** çalıştırılmalıdır (Collection Runner veya Newman).
- Koleksiyon düzeyindeki pre-request betiği `User-Agent: Mozilla/5.0` ekler (canlı servisin bot filtresi için).
- Adı `[HATA H-xx]` ile başlayan 12 istek, gereksinimdeki doğru davranışı bekler. Uygulamadaki kasıtlı hatalar
  nedeniyle bu isteklerin testleri **kırmızıdır**; her biri RAPOR Bölüm 9'daki bir hata kaydına karşılık gelir.

## Çalıştırma

```bash
npm i -g newman newman-reporter-htmlextra
# Yerel
newman run docs/postman/bankaccount.postman_collection.json -e docs/postman/BIL002-Yerel.postman_environment.json
# Canlı (token'ı ortam dosyasına yazmadan komut satırından verin)
newman run docs/postman/bankaccount.postman_collection.json -e docs/postman/BIL002-Canli.postman_environment.json \
  --env-var "baseUrl=https://lab.mykucukkara.com/s/$BIL002_TOKEN" \
  --reporters cli,htmlextra --reporter-htmlextra-export docs/postman/sonuclar/newman-canli.html
```

## Yerel koşu özeti (`sonuclar/newman-yerel-*`)

50 istek, 172 doğrulama; 24 doğrulama başarısız. Başarısızların **tamamı** `[HATA]` isteklerinde
(H-01, H-03, H-04, H-05, H-08, H-09, H-10, H-11, H-12, H-14, H-16). `[HATA]` olmayan istekte başarısızlık yok.

## Canlı koşu özeti (`sonuclar/newman-canli-*`) — 17.12.2026

50 istek, 172 doğrulama; 24 doğrulama başarısız. Sonuç yerel koşuyla birebir aynı: başarısızların tamamı aynı 12 `[HATA]`
isteğinde. Ortalama yanıt süresi 549 ms (min 339, maks 994). Çıktılardaki token `<TOKEN>` olarak maskelendi.
