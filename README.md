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

## Spring Security & JWT Entegrasyonu

Kullanıcı adı/şifre ile giriş yapıp JWT (Bearer Token) alınabilen, stateless authentication ve
rol bazlı (ADMIN/USER) authorization akışı oluşturuldu. Şifreler BCrypt ile hash'lenir. Token
doğrulaması kendi yazdığımız bir `OncePerRequestFilter` (JWT filtre yapısı) ile Spring Security
filter zincirinde gerçekleştiriliyor. Register endpoint'i olmadığı için uygulama ilk açılışında
`users` tablosu boşsa bir admin ve bir user hesabı otomatik seed ediliyor.

Kod `com.sikayetvar.beStaj.auth` paketinde:
- `entity` / `repository` – `User` entity'si, `Role` enum'ı (ADMIN, USER)
- `dto` – giriş isteği/cevabı modelleri
- `service` – `AuthService` ile login akışı
- `security` – `JwtService`, `JwtAuthenticationFilter`, `SecurityConfig`, `CustomUserDetailsService`,
  özel `AuthenticationEntryPoint`/`AccessDeniedHandler` (401/403 diğer hatalarla tutarlı
  `ProblemDetail` formatında dönüyor)
- `controller` – `/auth/login` endpoint'i
- `exception` – giriş hatalarının yönetimi

Yetki tablosu:

| Endpoint | Yetki |
|----------|-------|
| GET /api/books/** | USER, ADMIN |
| POST /api/books/** | ADMIN |
| PUT /api/books/** | ADMIN |
| DELETE /api/books/** | ADMIN |
| /api/ai/** (diğer tüm endpoint'ler) | Giriş yapmış herhangi bir kullanıcı |

### Çalıştırmadan önce

`application.properties.example`'a `jwt.secret` (zorunlu, default yok) ve `jwt.expiration-ms`
(opsiyonel, varsayılan 1 saat) eklendi.

### Çalıştırma

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "admin123"}'
```

Dönen token ile korumalı endpoint'lere erişim:

```bash
curl http://localhost:8080/api/books \
  -H "Authorization: Bearer <token>"
```

### Testler

```bash
./gradlew test
```

## Kitap Etiket Önerisi (AI)

Kitap detayına (başlık, yazar(lar), yayın yılı) göre AI ile tam olarak 3 anahtar kelime/etiket
üretiliyor. Üretim ve okuma ayrı endpoint'lere bölündü: `POST` etiketleri üretip kalıcı olarak
kaydediyor (daha önce üretilmişse tekrar AI'a gitmeden mevcut etiketleri dönüyor, yani idempotent),
`GET` ise sadece kayıtlı etiketleri okuyor, hiçbir zaman AI'a gitmiyor ve hiç üretilmemişse boş
liste dönüyor.

Kod `com.sikayetvar.beStaj.book` paketinde, ayrı bir servis açmak yerine mevcut
`BookService`/`BookController` üzerine eklendi (projede zaten kurulu olan "her aggregate için
tek servis" deseni korundu). AI çağrısı için `ai` paketindeki `AiChatService` arayüzü kullanıldı.
AI çağrısı `@Transactional` dışında yapılıyor, sadece veritabanı yazımı transaction içinde —
dış API beklenirken transaction/connection pool açık kalmıyor. `OpenAiIntegrationException` ve
doğrulama (`@Valid`) hataları ortak, global `CommonExceptionHandler` üzerinden; AI'dan gelen
yanıtın JSON olarak parse edilememesi ise Book modülüne özel `TagParsingException` ile
yönetiliyor.

### Çalıştırma

```bash
curl -X POST http://localhost:8080/api/books/{id}/tags
```

```bash
curl http://localhost:8080/api/books/{id}/tags
```

### Testler

```bash
./gradlew test
```
