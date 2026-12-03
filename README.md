# UniEvent — Этап 3: Межсервисный протокол gRPC и Protocol Buffers

Система управления университетскими мероприятиями, регистрацией студентов, выдачей билетов и рассылкой уведомлений. Проект демонстрирует последовательную эволюцию архитектуры от классического монолита к распределённому отказоустойчивому кластеру с подтверждением каждого этапа нагрузочными тестами и бенчмарками.

Перевод внутреннего взаимодействия между `event-service` и `notification-service` на бинарный протокол gRPC (HTTP/2 + Protobuf) с поддержкой дедлайнов (`1500 мс`), серверного стриминга и переключателем режимов `rest` / `grpc`.

---

## Быстрая навигация по отчётам и веткам

| Этап | Тема | Ветка / Тег | Отчёт (Markdown) | Ключевые артефакты |
|:---:|---|---|---|---|
| **ЛР0** | Исходный монолит (Baseline) | `lab-0` / `lab0-baseline` | [docs/lab0-baseline.md](docs/lab0-baseline.md) | [results_lab1.csv](benchmark/results_lab1.csv), [load_generator.py](benchmark/load_generator.py) |
| **ЛР1** | Модульный монолит (Clean Architecture, ArchUnit) | `lab-1` / `lab1-modular-monolith` | [docs/lab1-modular-monolith.md](docs/lab1-modular-monolith.md) | [ArchitectureRulesTest.java](event-service/src/test/java/ru/unievents/arch/ArchitectureRulesTest.java), [InMemoryEventRepositoryAdapter.java](event-service/src/main/java/ru/unievents/events/infrastructure/persistence/InMemoryEventRepositoryAdapter.java) |
| **ЛР2** | REST-декомпозиция, PostgreSQL 16 (10 таблиц, 2 ГБ) | `lab-2` / `lab2-rest-decomposition` | [docs/lab2-rest-decomposition.md](docs/lab2-rest-decomposition.md) | [openapi-contracts.yaml](docs/openapi-contracts.yaml), [01-init-schema.sql](init-db/01-init-schema.sql), [seed_data.py](benchmark/seed_data.py) |
| **ЛР3** | Межсервисный протокол gRPC и Protocol Buffers | `lab-3` / `lab3-grpc` | [docs/lab3-grpc.md](docs/lab3-grpc.md) | [notifications.proto](proto/notifications.proto), [GrpcNotificationClient.java](event-service/src/main/java/ru/unievents/notifications/infrastructure/grpc/GrpcNotificationClient.java), [results_lab3.csv](benchmark/results_lab3.csv) |

* **Сводная таблица архитектурных компромиссов:** [docs/tradeoff-table.md](docs/tradeoff-table.md)
* **Контракты API:** [OpenAPI 3.0 (REST)](docs/openapi-contracts.yaml) | [Protocol Buffers (gRPC)](proto/notifications.proto)
* **Аналитический ноутбук (Jupyter):** [benchmark/analysis.ipynb](benchmark/analysis.ipynb)

---

## Сравнительные графики производительности (ЛР1 — ЛР3)

![Сравнение пропускной способности (Throughput, RPS)](benchmark/throughput_comparison.png)

![Сравнение времени отклика (Latency)](benchmark/latency_comparison.png)

---

## Мониторинг (Grafana)
- `unievent-grafana`: `http://localhost:3000` (дашборды HTTP, JVM и ресурсов Docker)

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

### Запуск сервисов через Docker Compose:
```bash
mvn clean package -DskipTests
docker compose up -d --build
```

---

## База данных, генерация 2+ ГБ данных и бенчмарки

```bash
python benchmark/seed_data.py --mode full_2gb
python benchmark/seed_data.py --check-only
python benchmark/load_generator.py --duration 10 --concurrency 10
python benchmark/generate_charts.py
```
