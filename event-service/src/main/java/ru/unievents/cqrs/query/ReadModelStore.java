package ru.unievents.cqrs.query;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class ReadModelStore {
    private final Map<Long, EventSummaryReadModel> eventSummaries = new ConcurrentHashMap<>();
    private final Map<String, Map<Long, ParticipantRegistrationReadModel>> participantTickets = new ConcurrentHashMap<>();
    private final AtomicLong globalVersion = new AtomicLong(0);
    private final AtomicLong lastProjectionLagMs = new AtomicLong(0);

    public long incrementVersion() {
        return globalVersion.incrementAndGet();
    }

    public long currentVersion() {
        return globalVersion.get();
    }

    public void saveEventSummary(EventSummaryReadModel summary) {
        eventSummaries.put(summary.eventId(), summary);
    }

    public Optional<EventSummaryReadModel> findEventSummary(Long eventId) {
        return Optional.ofNullable(eventSummaries.get(eventId));
    }

    public List<EventSummaryReadModel> findAllEventSummaries() {
        return eventSummaries.values().stream()
                .sorted(Comparator.comparing(EventSummaryReadModel::eventId))
                .toList();
    }

    public void upsertParticipantTicket(ParticipantRegistrationReadModel model) {
        String key = model.studentEmail().toLowerCase();
        participantTickets
                .computeIfAbsent(key, k -> new ConcurrentHashMap<>())
                .put(model.registrationId(), model);
    }

    public List<ParticipantRegistrationReadModel> findParticipantTickets(String email) {
        if (email == null) {
            return List.of();
        }
        Map<Long, ParticipantRegistrationReadModel> entries = participantTickets.get(email.trim().toLowerCase());
        if (entries == null || entries.isEmpty()) {
            return List.of();
        }
        List<ParticipantRegistrationReadModel> list = new ArrayList<>(entries.values());
        list.sort(Comparator.comparing(ParticipantRegistrationReadModel::registrationId));
        return list;
    }

    public void setLastProjectionLagMs(long lagMs) {
        lastProjectionLagMs.set(Math.max(0L, lagMs));
    }

    public long getLastProjectionLagMs() {
        return lastProjectionLagMs.get();
    }

    public int countEvents() {
        return eventSummaries.size();
    }

    public void clearAll() {
        eventSummaries.clear();
        participantTickets.clear();
        globalVersion.set(0);
        lastProjectionLagMs.set(0);
    }
}
