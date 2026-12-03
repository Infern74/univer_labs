# UniEvent — Этап 1: Модульный монолит (Clean Architecture & ArchUnit)

Система управления университетскими мероприятиями, регистрацией студентов, выдачей билетов и рассылкой уведомлений. Проект демонстрирует последовательную эволюцию архитектуры от классического монолита к распределённому отказоустойчивому кластеру с подтверждением каждого этапа нагрузочными тестами и бенчмарками.

Разделение монолита на изолированные бизнес-модули (`events`, `registrations`, `notifications`) по правилам гексагональной архитектуры (Ports & Adapters), внедрение автоматического контроля зависимостей через ArchUnit и проведение эксперимента с подменой БД на In-Memory (`ConcurrentHashMap`).

---

## Быстрая навигация по отчётам и веткам

| Этап | Тема | Ветка / Тег | Отчёт (Markdown) | Ключевые артефакты |
|:---:|---|---|---|---|
| **ЛР0** | Исходный монолит (Baseline) | `lab-0` / `lab0-baseline` | [docs/lab0-baseline.md](docs/lab0-baseline.md) | [results_lab1.csv](benchmark/results_lab1.csv), [load_generator.py](benchmark/load_generator.py) |
| **ЛР1** | Модульный монолит (Clean Architecture, ArchUnit) | `lab-1` / `lab1-modular-monolith` | [docs/lab1-modular-monolith.md](docs/lab1-modular-monolith.md) | [ArchitectureRulesTest.java](event-service/src/test/java/ru/unievents/arch/ArchitectureRulesTest.java), [InMemoryEventRepositoryAdapter.java](event-service/src/main/java/ru/unievents/events/infrastructure/persistence/InMemoryEventRepositoryAdapter.java) |

* **Сводная таблица архитектурных компромиссов:** [docs/tradeoff-table.md](docs/tradeoff-table.md)

---

## Сравнительные графики производительности (ЛР0 vs ЛР1)

![Сравнение пропускной способности (Throughput, RPS)](benchmark/throughput_comparison.png)

![Сравнение времени отклика (Latency)](benchmark/latency_comparison.png)

---

## Быстрый старт и запуск

### Требования:
- Java 21 LTS
- Maven 3.9+
- Docker и Docker Compose (для запуска кластера с лимитами ресурсов)
- Python 3.10+ (для генератора нагрузки и построения графиков)

### Сборка и запуск тестов (включая ArchUnit и In-Memory эксперимент):
```bash
mvn clean test
```

---

## Бенчмарки

```bash
python benchmark/load_generator.py --duration 10 --concurrency 10
```
