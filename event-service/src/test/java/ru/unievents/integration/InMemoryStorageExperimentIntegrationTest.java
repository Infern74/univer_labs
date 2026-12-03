package ru.unievents.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import ru.unievents.events.application.dto.CreateEventRequest;
import ru.unievents.events.application.service.EventService;
import ru.unievents.events.domain.repository.EventRepository;
import ru.unievents.events.infrastructure.persistence.InMemoryEventRepositoryAdapter;
import ru.unievents.registrations.application.dto.CreateRegistrationRequest;
import ru.unievents.registrations.application.service.RegistrationService;
import ru.unievents.registrations.domain.repository.RegistrationRepository;
import ru.unievents.registrations.infrastructure.persistence.InMemoryRegistrationRepositoryAdapter;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("in-memory")
@org.springframework.test.context.TestPropertySource(properties = "unievent.notifications.mode=in-process")
@DisplayName("Тестирование In-Memory репозитория без изменения доменного слоя")
public class InMemoryStorageExperimentIntegrationTest {

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private EventService eventService;

    @Autowired
    private RegistrationService registrationService;

    @Test
    @DisplayName("Подтверждение: активны именно In-Memory адаптеры хранилища")
    void verifyInMemoryAdaptersInjected() {
        assertTrue(eventRepository instanceof InMemoryEventRepositoryAdapter, 
                "Должен быть внедрен InMemoryEventRepositoryAdapter");
        assertTrue(registrationRepository instanceof InMemoryRegistrationRepositoryAdapter, 
                "Должен быть внедрен InMemoryRegistrationRepositoryAdapter");
    }

    @Test
    @DisplayName("Полный цикл создания мероприятия и регистрации работает идентично в In-Memory хранилище")
    void testFullFlowWithInMemoryStorage() {
        var event = eventService.createEvent(new CreateEventRequest(
                "In-Memory Experiment Event",
                "Проверка подмены хранилища",
                "Онлайн",
                LocalDateTime.now().plusDays(7),
                50
        ));

        assertNotNull(event.id());

        var reg = registrationService.register(new CreateRegistrationRequest(
                event.id(),
                "Студент Инмемори",
                "inmemory.student@university.edu"
        ), "idemp-in-mem-1");

        assertNotNull(reg.id());
        assertNotNull(reg.ticketNumber());
        assertEquals("inmemory.student@university.edu", reg.studentEmail());

        var foundReg = registrationRepository.findById(reg.id());
        assertTrue(foundReg.isPresent());
        assertEquals("Студент Инмемори", foundReg.get().getStudentName());
    }
}
