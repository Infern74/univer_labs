package ru.unievents.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import ru.unievents.notifications.domain.model.Notification;
import ru.unievents.notifications.domain.model.NotificationStatus;
import ru.unievents.notifications.domain.port.NotificationSender;
import ru.unievents.registrations.application.dto.CreateRegistrationRequest;
import ru.unievents.registrations.application.dto.RegistrationDto;
import ru.unievents.registrations.application.service.RegistrationService;
import ru.unievents.registrations.infrastructure.persistence.OutboxEventJpaEntity;
import ru.unievents.registrations.infrastructure.persistence.OutboxProcessor;
import ru.unievents.registrations.infrastructure.persistence.SpringDataOutboxEventRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
@DisplayName("Тестирование Transactional Outbox / Saga паттерна распределенной согласованности")
public class OutboxSagaIntegrationTest {

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private SpringDataOutboxEventRepository outboxRepository;

    @Autowired
    private OutboxProcessor outboxProcessor;

    @MockBean
    private NotificationSender notificationSender;

    @Test
    @DisplayName("Атомарное сохранение Outbox события и успешная асинхронная доставка воркером")
    void testTransactionalOutboxDelivery() {
        when(notificationSender.send(any())).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            return new Notification(101L, n.getRecipientEmail(), n.getSubject(), n.getMessage(), NotificationStatus.SENT, LocalDateTime.now());
        });

        CreateRegistrationRequest request = new CreateRegistrationRequest(
                1L,
                "Иван Студент",
                "outbox_student@sfedu.ru"
        );

        RegistrationDto dto = registrationService.register(request, "idemp-outbox-" + System.currentTimeMillis());
        assertNotNull(dto.id());

        List<OutboxEventJpaEntity> pendingEvents = outboxRepository.findByStatusOrderByCreatedAtAsc("PENDING");
        assertFalse(pendingEvents.isEmpty(), "Outbox событие должно быть создано в статусе PENDING");

        OutboxEventJpaEntity event = pendingEvents.stream()
                .filter(e -> e.getPayload().contains("outbox_student@sfedu.ru"))
                .findFirst()
                .orElse(null);

        assertNotNull(event, "Событие для созданной регистрации должно присутствовать в Outbox");
        assertEquals("REGISTRATION", event.getAggregateType());
        assertEquals("REGISTRATION_CREATED", event.getEventType());

        int processed = outboxProcessor.processPendingEvents();
        assertTrue(processed >= 1, "Воркер должен успешно обработать хотя бы одно ожидающее событие");

        OutboxEventJpaEntity updatedEvent = outboxRepository.findById(event.getId()).orElseThrow();
        assertEquals("SENT", updatedEvent.getStatus(), "После успешной отправки статус должен стать SENT");
        assertNotNull(updatedEvent.getProcessedAt(), "Время обработки processedAt должно быть зафиксировано");
        assertEquals(0, updatedEvent.getRetryCount(), "При успешной отправке счетчик retry_count должен быть 0");
    }

    @Test
    @DisplayName("Отказоустойчивость Outbox: при сетевом сбое инкрементируется retry_count, а при исчерпании лимита фиксируется FAILED")
    void testTransactionalOutboxRetryAndFailure() {
        when(notificationSender.send(any())).thenThrow(new RuntimeException("Simulated network outage to notification-service"));

        CreateRegistrationRequest request = new CreateRegistrationRequest(
                1L,
                "Сбойный Студент",
                "fail_student@sfedu.ru"
        );

        RegistrationDto dto = registrationService.register(request, "idemp-fail-" + System.currentTimeMillis());
        assertNotNull(dto.id());

        List<OutboxEventJpaEntity> pendingEvents = outboxRepository.findByStatusOrderByCreatedAtAsc("PENDING");
        OutboxEventJpaEntity event = pendingEvents.stream()
                .filter(e -> e.getPayload().contains("fail_student@sfedu.ru"))
                .findFirst()
                .orElseThrow();

        outboxProcessor.processPendingEvents();
        OutboxEventJpaEntity afterFirstRetry = outboxRepository.findById(event.getId()).orElseThrow();
        assertEquals("PENDING", afterFirstRetry.getStatus(), "При первой неудачной попытке статус остается PENDING");
        assertEquals(1, afterFirstRetry.getRetryCount(), "Счетчик попыток должен стать 1");
        assertNull(afterFirstRetry.getProcessedAt(), "processedAt не должен быть выставлен при сбое");

        for (int i = 0; i < 4; i++) {
            outboxProcessor.processPendingEvents();
        }

        OutboxEventJpaEntity afterMaxRetries = outboxRepository.findById(event.getId()).orElseThrow();
        assertEquals("FAILED", afterMaxRetries.getStatus(), "После 5 неудачных попыток событие должно перейти в статус FAILED");
        assertEquals(5, afterMaxRetries.getRetryCount(), "Счетчик попыток должен достигнуть 5");
    }
}
