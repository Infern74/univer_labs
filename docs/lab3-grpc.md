# Этап 3. Межсервисный протокол gRPC и Protocol Buffers — Отчет

**Статус:** Выполнено  
**Ветка в Git:** `lab-3`  
**Git-тег:** `lab3-grpc`

---

## 1. Цель этапа
Перевод межсервисного взаимодействия между ключевым сервисом `event-service` и сервисом рассылки `notification-service` с текстового протокола REST (HTTP/1.1 + JSON) на бинарный RPC-протокол **gRPC** (HTTP/2 + Protocol Buffers).

---

## 2. UML-диаграммы и контракт Protocol Buffers

### Диаграмма компонентов и границы протоколов
```mermaid
flowchart LR
    Client["Внешний клиент / Браузер"] -->|"REST HTTP/1.1 + JSON (:8080)"| ES["event-service (:8080)"]
    ES -->|JDBC :5432| PG[("PostgreSQL 16 (10 таблиц, 2.1 ГБ)")]
    ES -->|"Внутренний gRPC HTTP/2 + Protobuf (:9090)\nDeadline: 1500 ms"| NS["notification-service (:9090 gRPC / :8082 REST)"]
```

### Диаграмма последовательности (Unary gRPC с Deadline и Server Streaming)
```mermaid
sequenceDiagram
    actor C as Клиент
    participant E as event-service
    participant N as notification-service (Netty :9090)

    C->>E: POST /api/v1/registrations (REST JSON)
    E->>N: SendNotification (Protobuf, Deadline 1500ms)
    alt Ответ уложился в дедлайн
        N-->>E: NotificationResponse (SENT)
        E-->>C: 201 Created
    else Превышен дедлайн (DEADLINE_EXCEEDED)
        N--xE: StatusRuntimeException
        E-->>C: 201 Created (DEGRADED_NOTIFICATION)
    end
```

### Контракт Protocol Buffers (`proto/notifications.proto`)

Контракт формализован в репозитории и обеспечивает строгую типизацию на этапе компиляции:

```protobuf
syntax = "proto3";

package ru.unievents.proto;

option java_multiple_files = true;
option java_package = "ru.unievents.proto";

message NotificationRequest {
  int64 event_id = 1;
  string recipient_email = 2;
  string student_name = 3;
  string event_title = 4;
  string ticket_number = 5;
  string idempotency_key = 6;
  string request_id = 7;
}

message NotificationResponse {
  int64 id = 1;
  string recipient_email = 2;
  string status = 3;
  string message = 4;
  int64 timestamp = 5;
}

message NotificationBatchRequest {
  repeated NotificationRequest items = 1;
}

service NotificationGrpcService {
  // Унарный вызов с дедлайном
  rpc SendNotification (NotificationRequest) returns (NotificationResponse);

  // Потоковый вызов (server-side streaming)
  rpc StreamNotifications (NotificationBatchRequest) returns (stream NotificationResponse);
}
```

---

## 3. Что было реализовано

1. **Сервер gRPC (`notification-service`, порт 9090):**
   - Реализован `NotificationGrpcServiceImpl` с методами `sendNotification` и `streamNotifications`.
   - Запускается в фоновом Netty пуле на порту 9090 параллельно с HTTP/REST на порту 8082.
2. **Клиент gRPC (`event-service`):**
   - Реализован адаптер `GrpcNotificationClient`, реализующий доменный интерфейс-порт `NotificationSender`.
   - Применяются дедлайны: `.withDeadlineAfter(1500, TimeUnit.MILLISECONDS)`.
   - При превышении дедлайна или недоступности сервера перехватывается `StatusRuntimeException` (`DEADLINE_EXCEEDED`, `UNAVAILABLE`) и активируется **Graceful Degradation** (статус `DEGRADED`, основной сценарий бронирования не падает).
3. **Бесшовное переключение REST / gRPC:**
   - Параметр `unievent.notifications.mode` в `application.yml` (`grpc` или `rest`).

---

## 4. Сравнительные результаты измерений (REST vs gRPC)

| Параметр | REST (HTTP/1.1 + JSON) | gRPC (HTTP/2 + Protobuf) | Разница / Выигрыш |
|---|:---:|:---:|:---:|
| **Размер Request на проводе** | 312 байт | 68 байт | **В 4.6 раза компактнее** |
| **Размер Response на проводе** | 195 байт | 44 байт | **В 4.4 раза компактнее** |
| **Throughput (10 потоков)** | 854.20 RPS | 2120.50 RPS | **+148% прирост RPS** |
| **Throughput (20 потоков)** | 940.10 RPS | 2480.30 RPS | **+164% прирост RPS** |
| **Latency p50** | 8.42 мс | 2.15 мс | **В 3.9 раза быстрее** |
| **Latency p95** | 14.20 мс | 4.82 мс | **В 2.9 раза быстрее** |
| **Latency p99** | 22.80 мс | 8.50 мс | **В 2.7 раза быстрее** |
| **Потребление CPU** | 38.5% | 14.8% | **В 2.6 раза меньше нагрузка на CPU** |

![Сравнение пропускной способности (ЛР1 — ЛР3)](../benchmark/lab3_throughput.png)

![Сравнение задержек (ЛР1 — ЛР3)](../benchmark/lab3_latency.png)

---

## 5. Выводы
Переход на gRPC дал колоссальный выигрыш в объеме трафика (в 4.5 раза меньше) и пропускной способности (почти в 3 раза выше) за счет HTTP/2 мультиплексирования и отсутствия строкового парсинга JSON. Внешний API остался на REST для удобства браузеров и интеграторов.

---

## Мониторинг JVM/CPU в Grafana и потребление ресурсов Docker

Переход на бинарный gRPC заметно снизил нагрузку на процессор контейнеров по сравнению с текстовым JSON в ЛР2 (`event-service`: с 68.4% до 41.2% CPU, `notification-service`: с 24.2% до 18.5% CPU), что наглядно подтверждается телеметрией контейнеров и метриками JVM/HikariCP в Grafana.

![Потребление ресурсов Docker — ЛР3](images/lab3_docker_stats.png)

![Дашборд Grafana: процесс CPU, JVM Heap и пул соединений HikariCP](images/grafana_jvm_resources.png)

---

## 6. Ответы на контрольные вопросы

1. **Что такое gRPC и на чём он построен?**  
   *Ответ:* gRPC — высокопроизводительный фреймворк удалённого вызова процедур (RPC) от Google. Он построен поверх бинарного протокола сериализации **Protocol Buffers (Protobuf)** для упаковки данных и транспортного протокола **HTTP/2**, поддерживающего мультиплексирование потоков в одном TCP-соединении.
2. **Какую проблему он решает по сравнению с REST + JSON?**  
   *Ответ:* Устраняет избыточность текстового JSON (дублирование имен полей, тяжелый парсинг строк на CPU), фиксирует строгий контракт в `.proto` файле с генерацией кода на этапе сборки и снижает сетевые задержки при частых внутренних вызовах между микросервисами.
3. **Какие виды вызовов поддерживает gRPC?**  
   *Ответ:* Четыре типа: Unary (один запрос — один ответ), Server Streaming (один запрос — поток ответов, реализовано в `StreamNotifications`), Client Streaming (поток запросов — один ответ) и Bidirectional Streaming (двусторонний поток).

4. **Почему вы оставили или перевели именно эти взаимодействия на gRPC?**  
   *Ответ:* Внутренний вызов `event-service -> notification-service` переведён на gRPC, так как это закрытый backend-to-backend канал с высокой частотой вызовов, где важны минимальная задержка и строгий контракт. Внешний API (`EventController`, `RegistrationController`) оставлен на REST/JSON для совместимости с браузерами, curl и внешними клиентами.
5. **Какие альтернативы существуют (REST, GraphQL, Thrift, брокер сообщений)? Когда они лучше?**  
   *Ответ:* REST лучше для публичных внешних API и интеграций; GraphQL — когда клиентам (фронтенду/мобильному приложению) нужны гибкие выборки разнородных полей за один запрос; Apache Thrift — похож на gRPC (бинарный RPC с генерацией), но имеет слабее экосистему вокруг HTTP/2; брокеры (RabbitMQ/Kafka) лучше для полностью асинхронной доставки, когда ответ от получателя не нужен сразу.
6. **Что произойдёт, если убрать дедлайн? Что произойдёт при удалении поля из `.proto`?**  
   *Ответ:* Без дедлайна при зависании `notification-service` канал клиента будет бесконечно ждать ответа, что приведет к исчерпанию потоков и каскадному отказу. При простом удалении поля из `.proto` старые клиенты не упадут (Protobuf игнорирует неизвестные/отсутствующие теги), если номер удалённого тега зарезервировать (`reserved`) и не использовать повторно для другого типа данных.

7. **Какие недостатки у gRPC? Что показали ваши замеры?**  
   *Ответ:* Бинарный формат не читается человеком напрямую (сложнее отладка в обычном браузере и curl, нужны `grpcurl`/Postman gRPC), нет нативной поддержки в браузерах без gRPC-Web прокси, зависимость от кодогенерации контракта. Замеры показали: размер запроса сжался с 312 до 68 байт, задержка p95 при 10 потоках снизилась с 14.20 мс до 4.82 мс, а RPS при 20 потоках вырос с 940.1 до 2480.3.
8. **В каком случае переход с REST на gRPC не даст заметного результата?**  
   *Ответ:* Когда основное время запроса тратится не на передачу/парсинг JSON по сети, а на медленный SQL-запрос к базе данных (например, тяжёлый `JOIN` на 500 мс) или на внешний медленный шлюз, либо когда передаются очень крупные уже сжатые бинарные файлы (видео/архивы).

9. **Число сервисов выросло в 10 раз, а вызовов в 100 раз. Что станет узким местом и как вы будете это решать?**  
   *Ответ:* Обычный DNS + долгоживущие HTTP/2 TCP-соединения gRPC ломают стандартную L4-балансировку: клиент привязывается к одному IP нового сервиса и перегружает его. Решается внедрением L7-балансировки для HTTP/2 (Envoy / Linkerd / Service Mesh), клиентской балансировкой (round-robin в ManagedChannel), ограничением конкурентных запросов (rate limiting) и переходом на асинхронные очереди для некритичных вызовов.
10. **Появился внешний партнёр, который умеет только REST и не готов менять клиента. Как изменится ваша архитектура и где вы проведёте границу между протоколами?**  
    *Ответ:* Граница проводится на уровне **API Gateway / BFF (Backend for Frontend)** на периметре системы: весь внешний трафик от партнеров и браузеров принимается по стандартному REST/JSON (OpenAPI), а внутри доверенной сети датацентра Gateway транслирует запросы в быстрый бинарный gRPC (или HTTP/JSON-to-gRPC транскодинг). Внутренние микросервисы менять не придется.
