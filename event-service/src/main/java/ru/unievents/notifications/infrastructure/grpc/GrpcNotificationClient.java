package ru.unievents.notifications.infrastructure.grpc;

import io.grpc.*;
import io.grpc.stub.ClientCalls;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import ru.unievents.notifications.domain.model.Notification;
import ru.unievents.notifications.domain.model.NotificationStatus;
import ru.unievents.notifications.domain.port.NotificationSender;

import jakarta.annotation.PreDestroy;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(name = "unievent.notifications.mode", havingValue = "grpc")
public class GrpcNotificationClient implements NotificationSender {
    private static final Logger log = LoggerFactory.getLogger(GrpcNotificationClient.class);

    private final ManagedChannel channel;
    private final int deadlineMs;

    @Autowired
    public GrpcNotificationClient(
            @Value("${unievent.notifications.grpc.host:localhost}") String host,
            @Value("${unievent.notifications.grpc.port:9090}") int port,
            @Value("${unievent.notifications.grpc.deadline-ms:1500}") int deadlineMs) {
        this.deadlineMs = deadlineMs;
        this.channel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .keepAliveTime(30, TimeUnit.SECONDS)
                .build();
        log.info("[gRPC CLIENT INITIALIZED] Target={}:{}, deadline={}ms", host, port, deadlineMs);
    }

    public GrpcNotificationClient(ManagedChannel channel, int deadlineMs) {
        this.channel = channel;
        this.deadlineMs = deadlineMs;
    }

    @Override
    public Notification send(Notification notification) {
        long startTime = System.nanoTime();
        String requestId = MDC.get("requestId");
        if (requestId == null) requestId = "trace-" + System.currentTimeMillis();

        NotificationProtoRequest request = new NotificationProtoRequest(
                notification.getId() != null ? notification.getId() : 1L,
                notification.getRecipientEmail(),
                "Participant",
                notification.getSubject(),
                "TICK-GRPC-" + System.currentTimeMillis(),
                "idemp-" + System.currentTimeMillis(),
                requestId
        );

        try {
            CallOptions callOptions = CallOptions.DEFAULT
                    .withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS);

            NotificationProtoResponse response = ClientCalls.blockingUnaryCall(
                    channel,
                    NotificationGrpcServiceGrpc.getSendNotificationMethod(),
                    callOptions,
                    request
            );

            long elapsedNs = System.nanoTime() - startTime;
            log.info("[gRPC NOTIFICATION] Success to {} in {} ms (status={}, id={})",
                    notification.getRecipientEmail(), elapsedNs / 1_000_000.0, response.getStatus(), response.getId());

            notification.setId(response.getId());
            notification.setStatus(NotificationStatus.SENT);
            return notification;

        } catch (StatusRuntimeException ex) {
            long elapsedNs = System.nanoTime() - startTime;
            Status.Code code = ex.getStatus().getCode();
            log.warn("[gRPC NOTIFICATION FALLBACK] gRPC status={}, desc='{}' after {} ms. Graceful degradation applied.",
                    code, ex.getStatus().getDescription(), elapsedNs / 1_000_000.0);

            notification.setStatus(NotificationStatus.DEGRADED);
            return notification;
        } catch (Exception e) {
            long elapsedNs = System.nanoTime() - startTime;
            log.warn("[gRPC NOTIFICATION ERROR] Unexpected error after {} ms: {}. Graceful degradation applied.",
                    elapsedNs / 1_000_000.0, e.getMessage());
            notification.setStatus(NotificationStatus.DEGRADED);
            return notification;
        }
    }

    @PreDestroy
    public void shutdown() {
        if (channel != null && !channel.isShutdown()) {
            try {
                channel.shutdown().awaitTermination(2, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                channel.shutdownNow();
            }
        }
    }
}
