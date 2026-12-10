package ru.unievents.cqrs.command;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.unievents.cache.HotEventCacheService;
import ru.unievents.cqrs.query.EventProjectionUpdater;
import ru.unievents.events.application.dto.EventDto;
import ru.unievents.events.application.service.EventService;
import ru.unievents.registrations.application.dto.CreateRegistrationRequest;
import ru.unievents.registrations.application.dto.RegistrationDto;
import ru.unievents.registrations.application.service.RegistrationService;

@Service
public class RegistrationCommandHandler {
    private final RegistrationService registrationService;
    private final EventService eventService;
    private final EventProjectionUpdater projectionUpdater;
    private final HotEventCacheService hotEventCacheService;

    public RegistrationCommandHandler(
            RegistrationService registrationService,
            EventService eventService,
            EventProjectionUpdater projectionUpdater) {
        this(registrationService, eventService, projectionUpdater, null);
    }

    @Autowired
    public RegistrationCommandHandler(
            RegistrationService registrationService,
            EventService eventService,
            EventProjectionUpdater projectionUpdater,
            HotEventCacheService hotEventCacheService) {
        this.registrationService = registrationService;
        this.eventService = eventService;
        this.projectionUpdater = projectionUpdater;
        this.hotEventCacheService = hotEventCacheService;
    }

    public CommandResult register(RegisterParticipantCommand command) {
        RegistrationDto reg = registrationService.register(
                new CreateRegistrationRequest(
                        command.eventId(),
                        command.studentName(),
                        command.studentEmail()
                ),
                command.idempotencyKey()
        );
        EventDto event = eventService.getEventById(command.eventId());
        long version = projectionUpdater.projectChange(event, reg);
        if (hotEventCacheService != null) {
            hotEventCacheService.evict(command.eventId());
        }
        return new CommandResult(
                reg.id(),
                reg.eventId(),
                reg.ticketNumber(),
                reg.status().name(),
                version,
                "Command executed and read projection updated"
        );
    }

    public CommandResult cancel(CancelRegistrationCommand command) {
        RegistrationDto existing = registrationService.getRegistrationById(command.registrationId());
        registrationService.cancelRegistration(command.registrationId());
        RegistrationDto cancelled = registrationService.getRegistrationById(command.registrationId());
        EventDto event = eventService.getEventById(existing.eventId());
        long version = projectionUpdater.projectChange(event, cancelled);
        if (hotEventCacheService != null) {
            hotEventCacheService.evict(existing.eventId());
        }
        return new CommandResult(
                cancelled.id(),
                cancelled.eventId(),
                cancelled.ticketNumber(),
                cancelled.status().name(),
                version,
                "Cancellation executed and read projection updated"
        );
    }
}
