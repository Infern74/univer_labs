package ru.unievents.events.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.unievents.events.application.dto.CreateEventRequest;
import ru.unievents.events.application.dto.EventDto;
import ru.unievents.events.domain.exception.EventNotFoundException;
import ru.unievents.events.domain.model.Event;
import ru.unievents.events.domain.repository.EventRepository;

import java.util.List;

@Service
public class EventService {
    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Transactional
    public EventDto createEvent(CreateEventRequest request) {
        Event event = new Event(
            null,
            request.title(),
            request.description(),
            request.location(),
            request.startTime(),
            request.maxSeats(),
            0
        );
        Event saved = eventRepository.save(event);
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public EventDto getEventById(Long id) {
        Event event = eventRepository.findById(id)
            .orElseThrow(() -> new EventNotFoundException(id));
        return toDto(event);
    }

    @Transactional(readOnly = true)
    public List<EventDto> getAllEvents() {
        return eventRepository.findAll().stream()
            .map(this::toDto)
            .toList();
    }

    private EventDto toDto(Event event) {
        return new EventDto(
            event.getId(),
            event.getTitle(),
            event.getDescription(),
            event.getLocation(),
            event.getStartTime(),
            event.getMaxSeats(),
            event.getBookedSeats(),
            event.getMaxSeats() - event.getBookedSeats()
        );
    }
}
