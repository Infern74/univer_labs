# UniEvent — Этап 8: In-Memory кэширование и оптимизация производительности

Система управления университетскими мероприятиями, регистрацией студентов, выдачей билетов и рассылкой уведомлений. Проект демонстрирует последовательную эволюцию архитектуры от классического монолита к распределённому отказоустойчивому кластеру с подтверждением каждого этапа нагрузочными тестами и бенчмарками.

Ограниченный L1 LRU-кэш в памяти (`BoundedLruCache`, Redis `allkeys-lru`), защита от лавины промахов (Cache Stampede) через Singleflight, явная инвалидация кэша из обработчика команд CQRS и механизм прогрева каталога после холодного старта (`/api/v2/cache`).

---

## Быстрая навигация по отчётам и веткам

| Этап | Тема | Ветка / Тег | Отчёт (Markdown) | Ключевые артефакты |
|:---:|---|---|---|---|
| **ЛР0** | Исходный монолит (Baseline) | `lab-0` / `lab0-baseline` | [docs/lab0-baseline.md](docs/lab0-baseline.md) | [results_lab1.csv](benchmark/results_lab1.csv), [load_generator.py](benchmark/load_generator.py) |
| **ЛР1** | Модульный монолит (Clean Architecture, ArchUnit) | `lab-1` / `lab1-modular-monolith` | [docs/lab1-modular-monolith.md](docs/lab1-modular-monolith.md) | [ArchitectureRulesTest.java](event-service/src/test/java/ru/unievents/arch/ArchitectureRulesTest.java), [InMemoryEventRepositoryAdapter.java](event-service/src/main/java/ru/unievents/events/infrastructure/persistence/InMemoryEventRepositoryAdapter.java) |
| **ЛР2** | REST-декомпозиция, PostgreSQL 16 (10 таблиц, 2 ГБ) | `lab-2` / `lab2-rest-decomposition` | [docs/lab2-rest-decomposition.md](docs/lab2-rest-decomposition.md) | [openapi-contracts.yaml](docs/openapi-contracts.yaml), [01-init-schema.sql](init-db/01-init-schema.sql), [seed_data.py](benchmark/seed_data.py) |
| **ЛР3** | Межсервисный протокол gRPC и Protocol Buffers | `lab-3` / `lab3-grpc` | [docs/lab3-grpc.md](docs/lab3-grpc.md) | [notifications.proto](proto/notifications.proto), [GrpcNotificationClient.java](event-service/src/main/java/ru/unievents/notifications/infrastructure/grpc/GrpcNotificationClient.java), [results_lab3.csv](benchmark/results_lab3.csv) |
| **ЛР4** | Распределённая система (Nginx, Outbox Saga, Chaos Test) | `lab-4` / `lab4-distributed-systems` | [docs/lab4-distributed-systems.md](docs/lab4-distributed-systems.md) | [nginx.conf](nginx/nginx.conf), [OutboxProcessor.java](event-service/src/main/java/ru/unievents/registrations/infrastructure/persistence/OutboxProcessor.java), [chaos_test.py](benchmark/chaos_test.py), [results_lab4.csv](benchmark/results_lab4.csv) |
| **ЛР5** | DDD, Bounded Context, Value Objects и ACL | `lab-5` / `lab5-ddd-bounded-context` | [docs/lab5-ddd-bounded-context.md](docs/lab5-ddd-bounded-context.md) | [SeatQuota.java](event-service/src/main/java/ru/unievents/events/domain/model/SeatQuota.java), [CatalogAntiCorruptionAdapter.java](event-service/src/main/java/ru/unievents/registrations/infrastructure/acl/CatalogAntiCorruptionAdapter.java), [DddBoundedContextTest.java](event-service/src/test/java/ru/unievents/ddd/DddBoundedContextTest.java), [results_lab5.csv](benchmark/results_lab5.csv) |
| **ЛР6** | Event-Driven Architecture (Брокер, Idempotency, DLQ) | `lab-6` / `lab6-event-driven` | [docs/lab6-event-driven.md](docs/lab6-event-driven.md) | [InMemoryEventBroker.java](event-service/src/main/java/ru/unievents/messaging/broker/InMemoryEventBroker.java), [IdempotentNotificationEventConsumer.java](event-service/src/main/java/ru/unievents/messaging/broker/IdempotentNotificationEventConsumer.java), [EventDrivenArchitectureTest.java](event-service/src/test/java/ru/unievents/eda/EventDrivenArchitectureTest.java), [results_lab6.csv](benchmark/results_lab6.csv) |
| **ЛР7** | CQRS (Разделение Command и Query, проекции, RYOW) | `lab-7` / `lab7-cqrs` | [docs/lab7-cqrs.md](docs/lab7-cqrs.md) | [RegistrationCommandHandler.java](event-service/src/main/java/ru/unievents/cqrs/command/RegistrationCommandHandler.java), [EventQueryHandler.java](event-service/src/main/java/ru/unievents/cqrs/query/EventQueryHandler.java), [CqrsIntegrationTest.java](event-service/src/test/java/ru/unievents/cqrs/CqrsIntegrationTest.java), [results_lab7.csv](benchmark/results_lab7.csv) |
| **ЛР8** | In-Memory кэш (LRU, TTL, Singleflight, Redis) | `lab-8` / `lab8-in-memory-high-performance` | [docs/lab8-in-memory-high-performance.md](docs/lab8-in-memory-high-performance.md) | [BoundedLruCache.java](event-service/src/main/java/ru/unievents/cache/BoundedLruCache.java), [HotEventCacheService.java](event-service/src/main/java/ru/unievents/cache/HotEventCacheService.java), [HighPerformanceCacheTest.java](event-service/src/test/java/ru/unievents/cache/HighPerformanceCacheTest.java), [results_lab8.csv](benchmark/results_lab8.csv) |

* **Сводная таблица архитектурных компромиссов:** [docs/tradeoff-table.md](docs/tradeoff-table.md)
* **Контракты API:** [OpenAPI 3.0 (REST)](docs/openapi-contracts.yaml) | [Protocol Buffers (gRPC)](proto/notifications.proto)
* **Аналитический ноутбук (Jupyter):** [benchmark/analysis.ipynb](benchmark/analysis.ipynb)

---

## Сравнительные графики производительности (ЛР1 — ЛР8)

![Сравнение пропускной способности (Throughput, RPS)](benchmark/throughput_comparison.png)

![Сравнение времени отклика (Latency)](benchmark/latency_comparison.png)

---

## Быстрый старт и запуск

### Требования:
- Java 21 LTS
- Maven 3.9+
- Docker и Docker Compose (для запуска кластера с лимитами ресурсов)
- Python 3.10+ (для генератора нагрузки и построения графиков)

### Сборка и запуск автотестов:
```bash
mvn clean test
```

### Запуск распределённого кластера через Docker Compose:
```bash
mvn clean package -DskipTests
docker compose up -d --build
```
Поднимаемые сервисы и лимиты ресурсов:
- `unievent-postgres` (`postgres:16-alpine`, порт `5432`, `1.0 CPU / 1024M RAM`) — СУБД с 10 доменными таблицами и `outbox_events`
- `unievent-grafana` (`grafana/grafana:latest`, порт `3000`, `0.5 CPU / 256M RAM`) — дашборды метрик HTTP, JVM, кластера и Docker
- `unievent-rabbitmq` (`rabbitmq:3.13-management-alpine`, порты `5672` и `15672`, `0.5 CPU / 512M RAM`) — брокер событий и менеджмент-консоль очередей/DLQ
- `unievent-redis` (`redis:7-alpine`, порт `6379`, `0.5 CPU / 256M RAM`, `maxmemory 128mb`, `allkeys-lru`) — внешний кэш горячих карточек мероприятий
- `unievent-nginx` (порт `8080`, `0.5 CPU / 128M RAM`) — балансировщик нагрузки Round-Robin с `proxy_next_upstream` failover
- `unievent-event-service-1` (порт `8081`, `1.0 CPU / 512M RAM`) — 1-й экземпляр сервиса мероприятий
- `unievent-event-service-2` (порт `8083`, `1.0 CPU / 512M RAM`) — 2-й экземпляр сервиса мероприятий
- `unievent-notification-service` (порты `8082` REST и `9090` gRPC, `0.5 CPU / 256M RAM`) — сервис уведомлений

---

## База данных, генерация 2+ ГБ данных и бенчмарки

```bash
# Наполнение базы PostgreSQL данными (режимы quick, medium, full_2gb до ~2.1-2.3 ГБ):
python benchmark/seed_data.py --mode full_2gb
python benchmark/seed_data.py --check-only

# Запуск генератора нагрузки по сценариям S1 (чтение), S2 (запись), S3 (80/20):
python benchmark/load_generator.py --duration 10 --concurrency 10

# Запуск тестирования отказоустойчивости (Chaos Failover при остановке одного узла):
python benchmark/chaos_test.py

# Построение сравнительных графиков Throughput и Latency:
python benchmark/generate_charts.py
```
