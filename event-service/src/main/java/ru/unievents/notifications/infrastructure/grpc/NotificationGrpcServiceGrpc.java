package ru.unievents.notifications.infrastructure.grpc;

import io.grpc.MethodDescriptor;
import io.grpc.Status;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

public final class NotificationGrpcServiceGrpc {

    public static final String SERVICE_NAME = "ru.unievents.proto.NotificationGrpcService";

    private NotificationGrpcServiceGrpc() {}

    private static final MethodDescriptor.Marshaller<NotificationProtoRequest> REQUEST_MARSHALLER =
            new MethodDescriptor.Marshaller<>() {
                @Override
                public InputStream stream(NotificationProtoRequest value) {
                    return new ByteArrayInputStream(value.toByteArray());
                }

                @Override
                public NotificationProtoRequest parse(InputStream stream) {
                    try {
                        return NotificationProtoRequest.parseFrom(stream);
                    } catch (IOException e) {
                        throw Status.INTERNAL.withDescription("Protobuf parse error: " + e.getMessage()).asRuntimeException();
                    }
                }
            };

    private static final MethodDescriptor.Marshaller<NotificationProtoResponse> RESPONSE_MARSHALLER =
            new MethodDescriptor.Marshaller<>() {
                @Override
                public InputStream stream(NotificationProtoResponse value) {
                    return new ByteArrayInputStream(value.toByteArray());
                }

                @Override
                public NotificationProtoResponse parse(InputStream stream) {
                    try {
                        return NotificationProtoResponse.parseFrom(stream);
                    } catch (IOException e) {
                        throw Status.INTERNAL.withDescription("Protobuf parse error: " + e.getMessage()).asRuntimeException();
                    }
                }
            };

    private static volatile MethodDescriptor<NotificationProtoRequest, NotificationProtoResponse> sendNotificationMethod;

    public static MethodDescriptor<NotificationProtoRequest, NotificationProtoResponse> getSendNotificationMethod() {
        MethodDescriptor<NotificationProtoRequest, NotificationProtoResponse> getSendNotificationMethod;
        if ((getSendNotificationMethod = NotificationGrpcServiceGrpc.sendNotificationMethod) == null) {
            synchronized (NotificationGrpcServiceGrpc.class) {
                if ((getSendNotificationMethod = NotificationGrpcServiceGrpc.sendNotificationMethod) == null) {
                    NotificationGrpcServiceGrpc.sendNotificationMethod = getSendNotificationMethod =
                            MethodDescriptor.<NotificationProtoRequest, NotificationProtoResponse>newBuilder()
                                    .setType(MethodDescriptor.MethodType.UNARY)
                                    .setFullMethodName(MethodDescriptor.generateFullMethodName(SERVICE_NAME, "SendNotification"))
                                    .setSampledToLocalTracing(true)
                                    .setRequestMarshaller(REQUEST_MARSHALLER)
                                    .setResponseMarshaller(RESPONSE_MARSHALLER)
                                    .build();
                }
            }
        }
        return getSendNotificationMethod;
    }

    private static volatile MethodDescriptor<NotificationProtoRequest, NotificationProtoResponse> streamNotificationsMethod;

    public static MethodDescriptor<NotificationProtoRequest, NotificationProtoResponse> getStreamNotificationsMethod() {
        MethodDescriptor<NotificationProtoRequest, NotificationProtoResponse> getStreamNotificationsMethod;
        if ((getStreamNotificationsMethod = NotificationGrpcServiceGrpc.streamNotificationsMethod) == null) {
            synchronized (NotificationGrpcServiceGrpc.class) {
                if ((getStreamNotificationsMethod = NotificationGrpcServiceGrpc.streamNotificationsMethod) == null) {
                    NotificationGrpcServiceGrpc.streamNotificationsMethod = getStreamNotificationsMethod =
                            MethodDescriptor.<NotificationProtoRequest, NotificationProtoResponse>newBuilder()
                                    .setType(MethodDescriptor.MethodType.SERVER_STREAMING)
                                    .setFullMethodName(MethodDescriptor.generateFullMethodName(SERVICE_NAME, "StreamNotifications"))
                                    .setSampledToLocalTracing(true)
                                    .setRequestMarshaller(REQUEST_MARSHALLER)
                                    .setResponseMarshaller(RESPONSE_MARSHALLER)
                                    .build();
                }
            }
        }
        return getStreamNotificationsMethod;
    }
}
