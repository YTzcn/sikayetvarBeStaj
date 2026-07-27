2025-2026 Yaz Dönemi Şikayetvar Backend&Ai Staj

## OpenAI Sohbet Entegrasyonu

DTO, Service ve Global Exception Handling yapılarıyla istenen istek/cevap akışı oluşturuldu.
Unit testleri yazıldı. Servis yazılırken class bağımlılıklarının azaltılması için interface
kullanıldı, bu sayede ileride eklenecek yeni AI providerlar için hazırlık yapıldı.

Kod `com.sikayetvar.beStaj.ai` paketinde:
- `dto` – istek/cevap modelleri
- `service` – `AiChatService` arayüzü ve OpenAI implementasyonu
- `controller` – `/api/ai/chat` endpoint'i
- `exception` – global hata yönetimi
- `config` – OpenAI bağlantı ayarları

### Çalıştırmadan önce

`application.properties.example` dosyasını `application.properties` olarak kopyala, OpenAI API
anahtarını `openai.api-key` alanına yaz:

```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

### Çalıştırma

```bash
./gradlew bootRun
```

```bash
curl -X POST http://localhost:8080/api/ai/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "Merhaba, nasılsın?"}'
```

### Testler

```bash
./gradlew test
```

## Kitap Etiket Önerisi (AI)

Kitap detayına (başlık, yazar(lar), yayın yılı) göre AI ile tam olarak 3 anahtar kelime/etiket
üretiliyor. İlk çağrıda üretilip veritabanına kalıcı olarak kaydediliyor, sonraki çağrılarda
tekrar AI'a gidilmeden kayıtlı etiketler dönülüyor.

Kod `com.sikayetvar.beStaj.book` paketinde, ayrı bir servis açmak yerine mevcut
`BookService`/`BookController` üzerine eklendi (projede zaten kurulu olan "her aggregate için
tek servis" deseni korundu). AI çağrısı için `ai` paketindeki `AiChatService` arayüzü kullanıldı.
`OpenAiIntegrationException` ve doğrulama (`@Valid`) hataları artık ortak, global
`CommonExceptionHandler` üzerinden yönetiliyor.

### Çalıştırma

```bash
curl http://localhost:8080/api/books/{id}/tags
```

### Testler

```bash
./gradlew test
```
