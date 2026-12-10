package ru.unievents.cqrs;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import ru.unievents.cqrs.command.CancelRegistrationCommand;
import ru.unievents.cqrs.command.CommandResult;
import ru.unievents.cqrs.command.RegisterParticipantCommand;
import ru.unievents.cqrs.command.RegistrationCommandHandler;
import ru.unievents.cqrs.query.EventProjectionUpdater;
import ru.unievents.cqrs.query.EventQueryHandler;
import ru.unievents.cqrs.query.EventSummaryReadModel;
import ru.unievents.cqrs.query.ParticipantRegistrationReadModel;
import ru.unievents.cqrs.query.ReadModelStore;
import ru.unievents.events.application.dto.CreateEventRequest;
import ru.unievents.events.application.dto.EventDto;
import ru.unievents.events.application.service.EventService;
import ru.unievents.notifications.domain.model.Notification;
import ru.unievents.notifications.domain.model.NotificationStatus;
import ru.unievents.notifications.domain.port.NotificationSender;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class CqrsIntegrationTest {

    @Autowired
    private EventService eventService;

    @Autowired
    private RegistrationCommandHandler commandHandler;

    @Autowired
    private EventQueryHandler queryHandler;

    @Autowired
    private EventProjectionUpdater projectionUpdater;

    @Autowired
    private ReadModelStore readModelStore;

    @MockBean
    private NotificationSender notificationSender;

    @BeforeEach
    void setUp() {
        projectionUpdater.setSimulatedAsyncDelayMs(0);
        when(notificationSender.send(any())).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            return new Notification(1L, n.getRecipientEmail(), n.getSubject(), n.getMessage(), NotificationStatus.SENT, LocalDateTime.now());
        });
    }

    @Test
    void commandUpdatesReadProjectionAndSupportsRyowRebuildAndCancel() {
        EventDto created = eventService.createEvent(new CreateEventRequest(
                "CQRS Митап",
                "Разделение чтения и записи",
                "Ауд. 205",
                LocalDateTime.now().plusDays(10),
                20
        ));

        String email = "cqrs.student." + System.nanoTime() + "@sfedu.ru";
        CommandResult regResult = commandHandler.register(new RegisterParticipantCommand(
                created.id(),
                "Анна Смирнова",
                email,
                "cqrs-key-" + System.nanoTime()
        ));

        assertNotNull(regResult.registrationId());
        assertTrue(regResult.projectionVersion() >= 1);

        EventSummaryReadModel summary = queryHandler.getEventSummaryConsistent(created.id(), regResult.projectionVersion());
        assertEquals(1, summary.bookedSeats());
        assertEquals(19, summary.availableSeats());
        assertEquals(1, summary.confirmedRegistrations());

        List<ParticipantRegistrationReadModel> tickets = queryHandler.getParticipantTickets(email);
        assertEquals(1, tickets.size());
        assertEquals("CQRS Митап", tickets.get(0).eventTitle());
        assertEquals(regResult.ticketNumber(), tickets.get(0).ticketNumber());

        readModelStore.clearAll();
        assertEquals(0, readModelStore.countEvents());

        int rebuilt = queryHandler.rebuildProjections();
        assertTrue(rebuilt >= 1);

        EventSummaryReadModel rebuiltSummary = queryHandler.getEventSummary(created.id());
        assertEquals(1, rebuiltSummary.bookedSeats());
        assertEquals(1, queryHandler.getParticipantTickets(email).size());

        CommandResult cancelResult = commandHandler.cancel(new CancelRegistrationCommand(regResult.registrationId()));
        assertEquals("CANCELLED", cancelResult.status());

        EventSummaryReadModel afterCancel = queryHandler.getEventSummaryConsistent(created.id(), cancelResult.projectionVersion());
        assertEquals(0, afterCancel.bookedSeats());
        assertEquals(20, afterCancel.availableSeats());
        assertEquals(1, afterCancel.cancelledRegistrations());
    }
}
