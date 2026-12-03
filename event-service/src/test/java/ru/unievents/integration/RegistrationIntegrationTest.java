package ru.unievents.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ru.unievents.events.application.dto.CreateEventRequest;
import ru.unievents.events.application.service.EventService;
import ru.unievents.registrations.application.dto.CreateRegistrationRequest;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("Интеграционные тесты API регистрации и идемпотентности")
public class RegistrationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EventService eventService;

    @Test
    @DisplayName("Штатный сценарий: создание мероприятия и успешная регистрация")
    void testCreateEventAndRegisterStudent() throws Exception {
        var eventDto = eventService.createEvent(new CreateEventRequest(
                "Интеграционный тест",
                "Описание",
                "Конференц-зал",
                LocalDateTime.now().plusDays(2),
                5
        ));

        CreateRegistrationRequest regRequest = new CreateRegistrationRequest(
                eventDto.id(),
                "Алексей Смирнов",
                "alex@university.edu"
        );

        mockMvc.perform(post("/api/v1/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.studentEmail").value("alex@university.edu"))
                .andExpect(jsonPath("$.ticketNumber").value(startsWith("TKT-")));
    }

    @Test
    @DisplayName("Идемпотентность: повторный запрос с тем же Idempotency-Key возвращает ту же регистрацию")
    void testIdempotencyKeyReturnsSameRegistration() throws Exception {
        var eventDto = eventService.createEvent(new CreateEventRequest(
                "Тест идемпотентности",
                "Описание",
                "Онлайн",
                LocalDateTime.now().plusDays(3),
                10
        ));

        CreateRegistrationRequest regRequest = new CreateRegistrationRequest(
                eventDto.id(),
                "Мария Иванова",
                "maria@university.edu"
        );

        String idempotencyKey = "unique-key-xyz-777";

        String firstResponse = mockMvc.perform(post("/api/v1/registrations")
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        Long firstId = objectMapper.readTree(firstResponse).get("id").asLong();
        String firstTicket = objectMapper.readTree(firstResponse).get("ticketNumber").asText();

        mockMvc.perform(post("/api/v1/registrations")
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(firstId))
                .andExpect(jsonPath("$.ticketNumber").value(firstTicket))
                .andExpect(jsonPath("$.notificationStatusNote").value(containsString("Idempotent response")));
    }

    @Test
    @DisplayName("Защита от дублирования: один студент не может зарегистрироваться на одно событие дважды")
    void testDuplicateRegistrationFails() throws Exception {
        var eventDto = eventService.createEvent(new CreateEventRequest(
                "Защита от дублей",
                "Описание",
                "Ауд 1",
                LocalDateTime.now().plusDays(1),
                10
        ));

        CreateRegistrationRequest regRequest = new CreateRegistrationRequest(
                eventDto.id(),
                "Сергей Васильев",
                "sergey@university.edu"
        );

        mockMvc.perform(post("/api/v1/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regRequest)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("уже зарегистрирован")));
    }
}
