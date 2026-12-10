package ru.unievents.ddd;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import ru.unievents.events.domain.exception.EventFullyBookedException;
import ru.unievents.events.domain.model.Event;
import ru.unievents.events.domain.model.EventId;
import ru.unievents.events.domain.model.SeatQuota;
import ru.unievents.events.domain.repository.EventRepository;
import ru.unievents.notifications.application.dto.NotificationDto;
import ru.unievents.notifications.application.service.NotificationService;
import ru.unievents.notifications.domain.model.NotificationStatus;
import ru.unievents.registrations.domain.model.EventSnapshot;
import ru.unievents.registrations.domain.model.Participant;
import ru.unievents.registrations.domain.model.Registration;
import ru.unievents.registrations.domain.model.RegistrationStatus;
import ru.unievents.registrations.domain.model.StudentEmail;
import ru.unievents.registrations.domain.model.TicketCode;
import ru.unievents.registrations.infrastructure.acl.CatalogAntiCorruptionAdapter;
import ru.unievents.registrations.infrastructure.acl.NotificationAntiCorruptionAdapter;

import java.time.LocalDateTime;
import java.util.Optional;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DddBoundedContextTest {

    @Test
    void seatQuotaAndEventAggregateEnforceInvariants() {
        EventId eventId = EventId.of(42L);
        assertEquals(42L, eventId.value());
        assertThrows(IllegalArgumentException.class, () -> EventId.of(0L));

        Event event = new Event(42L, "Хакатон ЮФУ", "Описание", "ИВТиПТ",
                LocalDateTime.now().plusDays(5), 2, 1);

        assertTrue(event.hasAvailableSeats());
        assertEquals(1, event.getAvailableSeats());

        event.bookSeat();
        assertFalse(event.hasAvailableSeats());
        assertThrows(EventFullyBookedException.class, event::bookSeat);
        assertThrows(IllegalArgumentException.class, () -> event.setMaxSeats(1));

        event.releaseSeat();
        assertEquals(1, event.getAvailableSeats());
        SeatQuota resized = event.getSeatQuota().resize(5);
        assertEquals(5, resized.maxSeats());
    }

    @Test
    void registrationValueObjectsValidateEmailTicketAndCancel() {
        StudentEmail email = new StudentEmail("  Student.Test@Sfedu.RU  ");
        assertEquals("Student.Test@Sfedu.RU", email.value());
        assertEquals("student.test@sfedu.ru", email.normalized());
        assertThrows(IllegalArgumentException.class, () -> new StudentEmail("invalid-email"));

        TicketCode code = TicketCode.generate();
        assertTrue(code.value().startsWith("TKT-"));

        Registration registration = new Registration(
                1L, 10L, "Иван Петров", "ivan@sfedu.ru",
                RegistrationStatus.CONFIRMED, null, null, "key-1"
        );
        assertEquals("Иван Петров", registration.getParticipant().fullName());
        registration.cancel();
        assertEquals(RegistrationStatus.CANCELLED, registration.getStatus());
        assertThrows(IllegalStateException.class, registration::cancel);
    }

    @Test
    void antiCorruptionLayerTranslatesExternalContexts() {
        EventRepository eventRepository = mock(EventRepository.class);
        Event domainEvent = new Event(7L, "День карьеры", "Ярмарка", "Актовый зал",
                LocalDateTime.now().plusDays(2), 10, 3);
        when(eventRepository.findById(7L)).thenReturn(Optional.of(domainEvent));
        when(eventRepository.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));

        CatalogAntiCorruptionAdapter catalogAcl = new CatalogAntiCorruptionAdapter(eventRepository);
        EventSnapshot snapshot = catalogAcl.loadSnapshot(7L);
        assertEquals(7, snapshot.availableSeats());
        assertTrue(snapshot.canAcceptMoreParticipants());

        EventSnapshot reserved = catalogAcl.reserveSeat(7L);
        assertEquals(6, reserved.availableSeats());

        NotificationService notificationService = mock(NotificationService.class);
        when(notificationService.sendTicketNotification("ivan@sfedu.ru", "День карьеры", "TKT-001"))
                .thenReturn(new NotificationDto(1L, "ivan@sfedu.ru", "Подтверждение", "msg", NotificationStatus.DEGRADED, null));

        NotificationAntiCorruptionAdapter notificationAcl = new NotificationAntiCorruptionAdapter(notificationService);
        var result = notificationAcl.dispatchTicket("ivan@sfedu.ru", "День карьеры", "TKT-001");
        assertFalse(result.delivered());
        assertTrue(result.degraded());
    }

    @Test
    void registrationContextUsesAclInsteadOfExternalModels() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("ru.unievents");

        noClasses()
                .that().resideInAnyPackage("..registrations.domain..", "..registrations.application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..events.domain.model..",
                        "..events.domain.repository..",
                        "..notifications.application.."
                )
                .check(classes);
    }
}
