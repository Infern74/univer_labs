package ru.unievents.cqrs.query;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.unievents.events.application.dto.EventDto;
import ru.unievents.events.application.service.EventService;
import ru.unievents.registrations.application.dto.RegistrationDto;
import ru.unievents.registrations.application.service.RegistrationService;
import ru.unievents.registrations.domain.model.RegistrationStatus;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class EventProjectionUpdater {
    private static final Logger log = LoggerFactory.getLogger(EventProjectionUpdater.class);

    private final ReadModelStore readModelStore;
    private final EventService eventService;
    private final RegistrationService registrationService;
    private final AtomicLong simulatedAsyncDelayMs = new AtomicLong(0);

    public EventProjectionUpdater(
            ReadModelStore readModelStore,
            EventService eventService,
            RegistrationService registrationService) {
        this.readModelStore = readModelStore;
        this.eventService = eventService;
        this.registrationService = registrationService;
    }

    public long projectChange(EventDto event, RegistrationDto registration) {
        long start = System.currentTimeMillis();
        long delay = simulatedAsyncDelayMs.get();
        if (delay > 0) {
            try {
                Thread.sleep(delay);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }

        List<RegistrationDto> registrations = registrationService.getRegistrationsForEvent(event.id());
        long confirmed = registrations.stream()
                .filter(r -> r.status() != RegistrationStatus.CANCELLED)
                .count();
        long cancelled = registrations.stream()
                .filter(r -> r.status() == RegistrationStatus.CANCELLED)
                .count();

        long version = readModelStore.incrementVersion();
        EventSummaryReadModel summary = new EventSummaryReadModel(
                event.id(),
                event.title(),
                event.location(),
                event.startTime(),
                event.maxSeats(),
                event.bookedSeats(),
                event.availableSeats(),
                confirmed,
                cancelled,
                version,
                Instant.now()
        );
        readModelStore.saveEventSummary(summary);

        if (registration != null) {
            readModelStore.upsertParticipantTicket(new ParticipantRegistrationReadModel(
                    registration.id(),
                    event.id(),
                    event.title(),
                    registration.studentName(),
                    registration.studentEmail(),
                    registration.ticketNumber(),
                    registration.status().name(),
                    registration.registeredAt()
            ));
        }

        long elapsed = System.currentTimeMillis() - start;
        readModelStore.setLastProjectionLagMs(elapsed);
        return version;
    }

    public int rebuildAll() {
        long start = System.currentTimeMillis();
        readModelStore.clearAll();
        List<EventDto> events = eventService.getAllEvents();
        int projected = 0;
        for (EventDto event : events) {
            List<RegistrationDto> regs = registrationService.getRegistrationsForEvent(event.id());
            long confirmed = regs.stream().filter(r -> r.status() != RegistrationStatus.CANCELLED).count();
            long cancelled = regs.stream().filter(r -> r.status() == RegistrationStatus.CANCELLED).count();
            long version = readModelStore.incrementVersion();
            readModelStore.saveEventSummary(new EventSummaryReadModel(
                    event.id(),
                    event.title(),
                    event.location(),
                    event.startTime(),
                    event.maxSeats(),
                    event.bookedSeats(),
                    event.availableSeats(),
                    confirmed,
                    cancelled,
                    version,
                    Instant.now()
            ));
            for (RegistrationDto reg : regs) {
                readModelStore.upsertParticipantTicket(new ParticipantRegistrationReadModel(
                        reg.id(),
                        event.id(),
                        event.title(),
                        reg.studentName(),
                        reg.studentEmail(),
                        reg.ticketNumber(),
                        reg.status().name(),
                        reg.registeredAt()
                ));
            }
            projected++;
        }
        long elapsed = System.currentTimeMillis() - start;
        readModelStore.setLastProjectionLagMs(elapsed);
        log.info("[CQRS REBUILD] Rebuilt {} event projections in {} ms", projected, elapsed);
        return projected;
    }

    public void setSimulatedAsyncDelayMs(long delayMs) {
        simulatedAsyncDelayMs.set(Math.max(0L, delayMs));
    }

    public long getSimulatedAsyncDelayMs() {
        return simulatedAsyncDelayMs.get();
    }
}
