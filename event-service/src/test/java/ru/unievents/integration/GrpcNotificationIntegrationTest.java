package ru.unievents.integration;

import io.grpc.*;
import io.grpc.stub.ServerCalls;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.*;
import ru.unievents.notifications.domain.model.Notification;
import ru.unievents.notifications.domain.model.NotificationStatus;
import ru.unievents.notifications.infrastructure.grpc.GrpcNotificationClient;
import ru.unievents.notifications.infrastructure.grpc.NotificationGrpcServiceGrpc;
import ru.unievents.notifications.infrastructure.grpc.NotificationProtoRequest;
import ru.unievents.notifications.infrastructure.grpc.NotificationProtoResponse;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Интеграционные тесты межсервисного взаимодействия по протоколу gRPC")
public class GrpcNotificationIntegrationTest {

    private Server grpcServer;
    private ManagedChannel channel;

    @BeforeEach
    void setUp() throws IOException {
        BindableService service = new BindableService() {
            @Override
            public ServerServiceDefinition bindService() {
                return ServerServiceDefinition.builder(NotificationGrpcServiceGrpc.SERVICE_NAME)
                        .addMethod(
                                NotificationGrpcServiceGrpc.getSendNotificationMethod(),
                                ServerCalls.asyncUnaryCall((NotificationProtoRequest req, StreamObserver<NotificationProtoResponse> observer) -> {
                                    if (req.getRecipientEmail().contains("timeout")) {
                                        try {
                                            Thread.sleep(400);
                                        } catch (InterruptedException ignored) {}
                                    }
                                    if (req.getRecipientEmail().contains("error")) {
                                        observer.onError(Status.INTERNAL.withDescription("Simulated gRPC crash").asRuntimeException());
                                        return;
                                    }
                                    NotificationProtoResponse resp = new NotificationProtoResponse(
                                            999L,
                                            req.getRecipientEmail(),
                                            "SENT",
                                            "gRPC confirmation",
                                            System.currentTimeMillis()
                                    );
                                    observer.onNext(resp);
                                    observer.onCompleted();
                                })
                        ).build();
            }
        };

        grpcServer = ServerBuilder.forPort(0)
                .addService(service)
                .build()
                .start();

        int port = grpcServer.getPort();
        channel = ManagedChannelBuilder.forAddress("localhost", port)
                .usePlaintext()
                .build();
    }

    @AfterEach
    void tearDown() throws InterruptedException {
        if (channel != null) {
            channel.shutdownNow().awaitTermination(2, TimeUnit.SECONDS);
        }
        if (grpcServer != null) {
            grpcServer.shutdownNow().awaitTermination(2, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("Успешный вызов gRPC: бинарная сериализация и получение подтверждения")
    void shouldSuccessfullySendNotificationViaGrpc() {
        GrpcNotificationClient client = new GrpcNotificationClient(channel, 2000);
        Notification notification = new Notification(
                null,
                "student@sfedu.ru",
                "Тема gRPC",
                "Сообщение gRPC",
                NotificationStatus.SENT,
                LocalDateTime.now()
        );

        Notification result = client.send(notification);

        assertEquals(NotificationStatus.SENT, result.getStatus());
        assertEquals(999L, result.getId());
    }

    @Test
    @DisplayName("Обработка дедлайна gRPC: при превышении лимита срабатывает Graceful Degradation")
    void shouldDegradeGracefullyWhenDeadlineExceeded() {
        GrpcNotificationClient client = new GrpcNotificationClient(channel, 50);
        Notification notification = new Notification(
                null,
                "timeout_student@sfedu.ru",
                "Тест дедлайна",
                "Сообщение",
                NotificationStatus.SENT,
                LocalDateTime.now()
        );

        Notification result = client.send(notification);

        assertEquals(NotificationStatus.DEGRADED, result.getStatus());
    }

    @Test
    @DisplayName("Обработка сбоя сервера gRPC: статус ошибки транслируется в DEGRADED без аварийного завершения")
    void shouldHandleServerGrpcErrorGracefully() {
        GrpcNotificationClient client = new GrpcNotificationClient(channel, 2000);
        Notification notification = new Notification(
                null,
                "error_student@sfedu.ru",
                "Тест ошибки",
                "Сообщение",
                NotificationStatus.SENT,
                LocalDateTime.now()
        );

        Notification result = client.send(notification);

        assertEquals(NotificationStatus.DEGRADED, result.getStatus());
    }
}
