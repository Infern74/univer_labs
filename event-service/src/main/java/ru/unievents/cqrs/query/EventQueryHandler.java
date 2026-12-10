package ru.unievents.cqrs.query;

import org.springframework.stereotype.Service;
import ru.unievents.events.application.dto.EventDto;
import ru.unievents.events.application.service.EventService;

import java.util.List;

@Service
public class EventQueryHandler {
    private final ReadModelStore readModelStore;
    private final EventProjectionUpdater projectionUpdater;
    private final EventService eventService;

    public EventQueryHandler(
            ReadModelStore readModelStore,
            EventProjectionUpdater projectionUpdater,
            EventService eventService) {
        this.readModelStore = readModelStore;
        this.projectionUpdater = projectionUpdater;
        this.eventService = eventService;
    }

    public List<EventSummaryReadModel> getAllEventsSummary() {
        if (readModelStore.countEvents() == 0) {
            projectionUpdater.rebuildAll();
        }
        return readModelStore.findAllEventSummaries();
    }

    public EventSummaryReadModel getEventSummary(Long eventId) {
        return readModelStore.findEventSummary(eventId).orElseGet(() -> {
            EventDto dto = eventService.getEventById(eventId);
            projectionUpdater.projectChange(dto, null);
            return readModelStore.findEventSummary(eventId)
                    .orElseThrow(() -> new IllegalStateException("Проекция для мероприятия " + eventId + " не найдена"));
        });
    }

    public EventSummaryReadModel getEventSummaryConsistent(Long eventId, long minVersion) {
        EventSummaryReadModel current = getEventSummary(eventId);
        if (current.projectionVersion() >= minVersion) {
            return current;
        }
        EventDto latestEvent = eventService.getEventById(eventId);
        projectionUpdater.projectChange(latestEvent, null);
        return getEventSummary(eventId);
    }

    public List<ParticipantRegistrationReadModel> getParticipantTickets(String email) {
        if (readModelStore.countEvents() == 0) {
            projectionUpdater.rebuildAll();
        }
        return readModelStore.findParticipantTickets(email);
    }

    public int rebuildProjections() {
        return projectionUpdater.rebuildAll();
    }

    public long getProjectionLagMs() {
        return readModelStore.getLastProjectionLagMs();
    }

    public long getCurrentVersion() {
        return readModelStore.currentVersion();
    }
}
