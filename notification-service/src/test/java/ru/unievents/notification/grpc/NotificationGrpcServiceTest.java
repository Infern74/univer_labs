package ru.unievents.notification.grpc;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тестирование gRPC сервиса уведомлений (NotificationGrpcServiceImpl)")
public class NotificationGrpcServiceTest {

    private NotificationGrpcServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new NotificationGrpcServiceImpl();
    }

    @Test
    @DisplayName("Успешная обработка унарного вызова SendNotification")
    void testSendNotificationSuccess() {
        NotificationProtoRequest request = new NotificationProtoRequest(
                1L,
                "student@sfedu.ru",
                "Иван Иванов",
                "HighLoad Conf",
                "TICK-001",
                "idemp-1",
                "trace-1"
        );

        AtomicReference<NotificationProtoResponse> responseRef = new AtomicReference<>();
        AtomicBoolean completed = new AtomicBoolean(false);

        service.sendNotification(request, new StreamObserver<>() {
            @Override
            public void onNext(NotificationProtoResponse value) {
                responseRef.set(value);
            }

            @Override
            public void onError(Throwable t) {
                fail("Unexpected error: " + t.getMessage());
            }

            @Override
            public void onCompleted() {
                completed.set(true);
            }
        });

        assertTrue(completed.get());
        assertNotNull(responseRef.get());
        assertEquals("SENT", responseRef.get().getStatus());
        assertEquals("student@sfedu.ru", responseRef.get().getRecipientEmail());
    }

    @Test
    @DisplayName("Валидация: пустой email возвращает статус INVALID_ARGUMENT")
    void testSendNotificationInvalidEmail() {
        NotificationProtoRequest request = new NotificationProtoRequest(
                1L,
                "",
                "Иван Иванов",
                "HighLoad Conf",
                "TICK-001",
                "idemp-1",
                "trace-1"
        );

        AtomicReference<Throwable> errorRef = new AtomicReference<>();

        service.sendNotification(request, new StreamObserver<>() {
            @Override
            public void onNext(NotificationProtoResponse value) {}

            @Override
            public void onError(Throwable t) {
                errorRef.set(t);
            }

            @Override
            public void onCompleted() {}
        });

        assertNotNull(errorRef.get());
        assertInstanceOf(StatusRuntimeException.class, errorRef.get());
        StatusRuntimeException sre = (StatusRuntimeException) errorRef.get();
        assertEquals(Status.Code.INVALID_ARGUMENT, sre.getStatus().getCode());
    }

    @Test
    @DisplayName("Потоковый вызов (server streaming): получение пачки обновлений")
    void testStreamNotifications() {
        NotificationProtoRequest request = new NotificationProtoRequest(
                1L,
                "batch@sfedu.ru",
                "Иван Иванов",
                "Batch Conf",
                "TICK-002",
                "idemp-2",
                "trace-2"
        );

        List<NotificationProtoResponse> responses = new ArrayList<>();
        AtomicBoolean completed = new AtomicBoolean(false);

        service.streamNotifications(request, new StreamObserver<>() {
            @Override
            public void onNext(NotificationProtoResponse value) {
                responses.add(value);
            }

            @Override
            public void onError(Throwable t) {
                fail("Streaming failed: " + t.getMessage());
            }

            @Override
            public void onCompleted() {
                completed.set(true);
            }
        });

        assertTrue(completed.get());
        assertEquals(3, responses.size());
    }
}
