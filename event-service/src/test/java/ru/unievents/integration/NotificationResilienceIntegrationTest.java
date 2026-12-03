package ru.unievents.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ru.unievents.events.application.dto.CreateEventRequest;
import ru.unievents.events.application.service.EventService;
import ru.unievents.registrations.application.dto.CreateRegistrationRequest;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = {
        "unievent.notifications.mode=rest",
        "unievent.notifications.url=http://localhost:59999/api/v1/notifications",
        "unievent.notifications.connect-timeout-ms=200",
        "unievent.notifications.read-timeout-ms=200"
})
@DisplayName("Тестирование отказа сервиса уведомлений и Graceful Degradation")
public class NotificationResilienceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EventService eventService;

    @Test
    @DisplayName("При недоступности сервиса уведомлений регистрация завершается успешно со статусом DEGRADED_NOTIFICATION")
    void testRegistrationSucceedsEvenIfNotificationServiceIsDown() throws Exception {
        var eventDto = eventService.createEvent(new CreateEventRequest(
                "Мероприятие в условиях отказа сети",
                "Проверка устойчивости",
                "Корпус Б",
                LocalDateTime.now().plusDays(5),
                20
        ));

        CreateRegistrationRequest regRequest = new CreateRegistrationRequest(
                eventDto.id(),
                "Ольга Павлова",
                "olga@university.edu"
        );

        mockMvc.perform(post("/api/v1/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.status").value("DEGRADED_NOTIFICATION"))
                .andExpect(jsonPath("$.notificationStatusNote").value(containsString("Notification service unavailable")));
    }
}
