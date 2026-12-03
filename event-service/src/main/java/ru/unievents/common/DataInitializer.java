package ru.unievents.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import ru.unievents.events.domain.model.Event;
import ru.unievents.events.domain.repository.EventRepository;

import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private final EventRepository eventRepository;

    public DataInitializer(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Override
    public void run(String... args) {
        if (eventRepository.count() == 0) {
            log.info("Инициализация начальных тестовых мероприятий...");
            eventRepository.save(new Event(
                null,
                "IT Spring Conference 2026",
                "Ежегодная студенческая IT-конференция по распределенным системам",
                "Главный корпус, Актовый зал",
                LocalDateTime.now().plusDays(10),
                500,
                0
            ));

            eventRepository.save(new Event(
                null,
                "AI Hackathon 2026",
                "Хакатон по разработке интеллектуальных агентов и микросервисов",
                "Технопарк, Коворкинг",
                LocalDateTime.now().plusDays(20),
                100,
                0
            ));

            eventRepository.save(new Event(
                null,
                "Clean Architecture Workshop",
                "Практический воркшоп по чистой архитектуре и ArchUnit",
                "Аудитория 304",
                LocalDateTime.now().plusDays(5),
                30,
                0
            ));

            log.info("Начальные мероприятия успешно загружены! Доступно мероприятий: {}", eventRepository.count());
        }
    }
}
