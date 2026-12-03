package ru.unievents.notification.grpc;

import io.grpc.BindableService;
import io.grpc.ServerServiceDefinition;
import io.grpc.Status;
import io.grpc.stub.ServerCalls;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicLong;

@Service
public class NotificationGrpcServiceImpl implements BindableService {
    private static final Logger log = LoggerFactory.getLogger(NotificationGrpcServiceImpl.class);
    private final AtomicLong counter = new AtomicLong(1000);

    @Override
    public ServerServiceDefinition bindService() {
        return ServerServiceDefinition.builder(NotificationGrpcServiceGrpc.SERVICE_NAME)
                .addMethod(
                        NotificationGrpcServiceGrpc.getSendNotificationMethod(),
                        ServerCalls.asyncUnaryCall(this::sendNotification)
                )
                .addMethod(
                        NotificationGrpcServiceGrpc.getStreamNotificationsMethod(),
                        ServerCalls.asyncServerStreamingCall(this::streamNotifications)
                )
                .build();
    }

    public void sendNotification(NotificationProtoRequest req, StreamObserver<NotificationProtoResponse> responseObserver) {
        if (req.getRecipientEmail() == null || req.getRecipientEmail().isBlank()) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("recipientEmail cannot be empty")
                    .asRuntimeException());
            return;
        }

        long id = counter.incrementAndGet();
        log.info("[gRPC DISPATCHED] ID={} to={} (ticket={})", id, req.getRecipientEmail(), req.getTicketNumber());

        NotificationProtoResponse resp = new NotificationProtoResponse(
                id,
                req.getRecipientEmail(),
                "SENT",
                "Registration confirmed via gRPC for event: " + req.getEventTitle(),
                System.currentTimeMillis()
        );

        responseObserver.onNext(resp);
        responseObserver.onCompleted();
    }

    public void streamNotifications(NotificationProtoRequest req, StreamObserver<NotificationProtoResponse> responseObserver) {
        log.info("[gRPC STREAMING STARTED] for recipient: {}", req.getRecipientEmail());
        try {
            for (int i = 1; i <= 3; i++) {
                long id = counter.incrementAndGet();
                NotificationProtoResponse resp = new NotificationProtoResponse(
                        id,
                        req.getRecipientEmail(),
                        "SENT",
                        "Streaming status update #" + i + " for event " + req.getEventTitle(),
                        System.currentTimeMillis()
                );
                responseObserver.onNext(resp);
                Thread.sleep(30);
            }
            responseObserver.onCompleted();
            log.info("[gRPC STREAMING COMPLETED]");
        } catch (InterruptedException e) {
            responseObserver.onError(Status.CANCELLED.withDescription("Stream interrupted").asRuntimeException());
        }
    }
}
