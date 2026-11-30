# LuciHubKazma — kaynak proje

Bu proje, mevcut AmethystTools 2.x 3x3 kazmalarını Vault/EssentialsX ekonomisiyle `/kazma` mağazasında satmak için hazırlanmıştır.

## Mağaza fiyatları ve süreleri

- Tahta: 75.000$ / 4 saat
- Taş: 150.000$ / 4 saat
- Demir: 375.000$ / 8 saat
- Altın: 425.000$ / 4 saat
- Elmas: 500.000$ / 12 saat
- Netherit: 750.000$ / 24 saat

Süre gerçek zamanlıdır. Süresi dolan işaretlenmiş kazma oyuncunun envanterinden silinir. İlk sürümde oyuncu başına aynı anda tek süreli mağaza kazması sınırı vardır.

## Gereksinimler

- Paper 26.3
- Java 25 (derleme ve sunucu çalışma ortamı)
- Vault
- EssentialsX Economy
- AmethystTools 2.x

## Derleme

Bu kaynak proje otomatik olarak GitHub Actions üzerinde derlenir; JAR dosyası Actions çıktısından indirilir. JAR üretmek için GitHub Actions iş akışı eklendi:

1. Bu klasörün içeriğini kendi GitHub hesabında yeni bir depoya yükle.
2. Depoda **Actions** sekmesini aç.
3. **Build LuciHubKazma** iş akışını seçip **Run workflow** düğmesine bas.
4. İşlem tamamlanınca sayfanın altındaki **Artifacts** bölümünden `LuciHubKazma` dosyasını indir.
5. ZIP içindeki `LuciHubKazma-1.0.0.jar` dosyasını sunucunun `plugins` klasörüne koy ve sunucuyu yeniden başlat.

## Komut ve izin

- `/kazma`
- `lucihubkazma.use` (varsayılan: herkese açık)

## Önemli test notu

İlk JAR sunucuya yüklendikten sonra önce test oyuncusuyla düşük bakiye/fiyat doğrulaması yapılmalıdır. Üretim sunucusunda kullanmadan önce satın alma, süre bitimi, yeniden giriş ve ölüm senaryoları test edilmelidir.
