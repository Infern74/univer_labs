package ru.unievents.registrations.infrastructure.acl;

import org.springframework.stereotype.Component;
import ru.unievents.events.domain.exception.EventNotFoundException;
import ru.unievents.events.domain.model.Event;
import ru.unievents.events.domain.repository.EventRepository;
import ru.unievents.registrations.domain.model.EventSnapshot;
import ru.unievents.registrations.domain.port.EventCatalogPort;

@Component
public class CatalogAntiCorruptionAdapter implements EventCatalogPort {
    private final EventRepository eventRepository;

    public CatalogAntiCorruptionAdapter(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Override
    public EventSnapshot loadSnapshot(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));
        return toSnapshot(event);
    }

    @Override
    public EventSnapshot reserveSeat(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));
        event.bookSeat();
        Event saved = eventRepository.save(event);
        return toSnapshot(saved);
    }

    @Override
    public void releaseSeat(Long eventId) {
        eventRepository.findById(eventId).ifPresent(event -> {
            event.releaseSeat();
            eventRepository.save(event);
        });
    }

    private EventSnapshot toSnapshot(Event event) {
        return new EventSnapshot(
                event.getId(),
                event.getTitle(),
                event.getStartTime(),
                event.getAvailableSeats()
        );
    }
}
