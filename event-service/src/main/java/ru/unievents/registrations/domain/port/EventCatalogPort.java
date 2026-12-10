package ru.unievents.registrations.domain.port;

import ru.unievents.registrations.domain.model.EventSnapshot;

public interface EventCatalogPort {
    EventSnapshot loadSnapshot(Long eventId);
    EventSnapshot reserveSeat(Long eventId);
    void releaseSeat(Long eventId);
}
