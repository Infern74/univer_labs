package ru.unievents.notification.grpc;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Component
public class NotificationGrpcServer {
    private static final Logger log = LoggerFactory.getLogger(NotificationGrpcServer.class);

    private final int port;
    private final NotificationGrpcServiceImpl service;
    private Server server;

    public NotificationGrpcServer(
            @Value("${grpc.server.port:9090}") int port,
            NotificationGrpcServiceImpl service) {
        this.port = port;
        this.service = service;
    }

    @PostConstruct
    public void start() throws IOException {
        server = ServerBuilder.forPort(port)
                .addService(service)
                .build()
                .start();
        log.info("[gRPC SERVER STARTED] Listening on port {}", port);
    }

    @PreDestroy
    public void stop() {
        if (server != null) {
            try {
                log.info("[gRPC SERVER STOPPING]");
                server.shutdown().awaitTermination(2, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                server.shutdownNow();
            }
        }
    }

    public int getPort() { return port; }
}
