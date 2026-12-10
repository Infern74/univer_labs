package ru.unievents.cqrs.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.unievents.cqrs.command.CancelRegistrationCommand;
import ru.unievents.cqrs.command.CommandResult;
import ru.unievents.cqrs.command.RegisterParticipantCommand;
import ru.unievents.cqrs.command.RegistrationCommandHandler;
import ru.unievents.cqrs.query.EventQueryHandler;
import ru.unievents.cqrs.query.EventSummaryReadModel;
import ru.unievents.cqrs.query.ParticipantRegistrationReadModel;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v2/cqrs")
public class CqrsController {
    private final RegistrationCommandHandler commandHandler;
    private final EventQueryHandler queryHandler;

    public CqrsController(RegistrationCommandHandler commandHandler, EventQueryHandler queryHandler) {
        this.commandHandler = commandHandler;
        this.queryHandler = queryHandler;
    }

    @PostMapping("/commands/registrations")
    public ResponseEntity<CommandResult> register(
            @Valid @RequestBody RegisterParticipantCommand command,
            @RequestHeader(value = "Idempotency-Key", required = false) String headerKey) {
        String effectiveKey = (command.idempotencyKey() != null && !command.idempotencyKey().isBlank())
                ? command.idempotencyKey()
                : headerKey;
        CommandResult result = commandHandler.register(new RegisterParticipantCommand(
                command.eventId(),
                command.studentName(),
                command.studentEmail(),
                effectiveKey
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @DeleteMapping("/commands/registrations/{id}")
    public ResponseEntity<CommandResult> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(commandHandler.cancel(new CancelRegistrationCommand(id)));
    }

    @GetMapping("/queries/events")
    public ResponseEntity<List<EventSummaryReadModel>> getAllEvents() {
        return ResponseEntity.ok(queryHandler.getAllEventsSummary());
    }

    @GetMapping("/queries/events/{id}")
    public ResponseEntity<EventSummaryReadModel> getEvent(
            @PathVariable Long id,
            @RequestParam(value = "minVersion", required = false) Long minVersion) {
        if (minVersion != null && minVersion > 0) {
            return ResponseEntity.ok(queryHandler.getEventSummaryConsistent(id, minVersion));
        }
        return ResponseEntity.ok(queryHandler.getEventSummary(id));
    }

    @GetMapping("/queries/participants/{email}/tickets")
    public ResponseEntity<List<ParticipantRegistrationReadModel>> getParticipantTickets(@PathVariable String email) {
        return ResponseEntity.ok(queryHandler.getParticipantTickets(email));
    }

    @PostMapping("/projections/rebuild")
    public ResponseEntity<Map<String, Object>> rebuildProjections() {
        int rebuilt = queryHandler.rebuildProjections();
        return ResponseEntity.ok(Map.of(
                "rebuiltEvents", rebuilt,
                "projectionVersion", queryHandler.getCurrentVersion(),
                "projectionLagMs", queryHandler.getProjectionLagMs()
        ));
    }

    @GetMapping("/projections/lag")
    public ResponseEntity<Map<String, Object>> getProjectionStatus() {
        return ResponseEntity.ok(Map.of(
                "projectionVersion", queryHandler.getCurrentVersion(),
                "projectionLagMs", queryHandler.getProjectionLagMs()
        ));
    }
}
