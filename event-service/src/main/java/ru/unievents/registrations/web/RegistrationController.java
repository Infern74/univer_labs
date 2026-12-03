package ru.unievents.registrations.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.unievents.registrations.application.dto.CreateRegistrationRequest;
import ru.unievents.registrations.application.dto.RegistrationDto;
import ru.unievents.registrations.application.service.RegistrationService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/registrations")
public class RegistrationController {
    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping
    public ResponseEntity<RegistrationDto> register(
            @Valid @RequestBody CreateRegistrationRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        RegistrationDto dto = registrationService.register(request, idempotencyKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RegistrationDto> getRegistrationById(@PathVariable Long id) {
        return ResponseEntity.ok(registrationService.getRegistrationById(id));
    }

    @GetMapping("/event/{eventId}")
    public ResponseEntity<List<RegistrationDto>> getRegistrationsForEvent(@PathVariable Long eventId) {
        return ResponseEntity.ok(registrationService.getRegistrationsForEvent(eventId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelRegistration(@PathVariable Long id) {
        registrationService.cancelRegistration(id);
        return ResponseEntity.noContent().build();
    }
}
