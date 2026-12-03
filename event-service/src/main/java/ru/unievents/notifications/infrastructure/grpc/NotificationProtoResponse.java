package ru.unievents.notifications.infrastructure.grpc;

import com.google.protobuf.CodedInputStream;
import com.google.protobuf.CodedOutputStream;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class NotificationProtoResponse {
    private long id;
    private String recipientEmail = "";
    private String status = "";
    private String message = "";
    private long timestamp;

    public NotificationProtoResponse() {}

    public NotificationProtoResponse(long id, String recipientEmail, String status, String message, long timestamp) {
        this.id = id;
        this.recipientEmail = recipientEmail != null ? recipientEmail : "";
        this.status = status != null ? status : "";
        this.message = message != null ? message : "";
        this.timestamp = timestamp;
    }

    public long getId() { return id; }
    public String getRecipientEmail() { return recipientEmail; }
    public String getStatus() { return status; }
    public String getMessage() { return message; }
    public long getTimestamp() { return timestamp; }

    public byte[] toByteArray() {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            CodedOutputStream cos = CodedOutputStream.newInstance(baos);
            if (id != 0) cos.writeInt64(1, id);
            if (!recipientEmail.isEmpty()) cos.writeString(2, recipientEmail);
            if (!status.isEmpty()) cos.writeString(3, status);
            if (!message.isEmpty()) cos.writeString(4, message);
            if (timestamp != 0) cos.writeInt64(5, timestamp);
            cos.flush();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Error encoding NotificationProtoResponse", e);
        }
    }

    public static NotificationProtoResponse parseFrom(InputStream is) throws IOException {
        CodedInputStream cis = CodedInputStream.newInstance(is);
        NotificationProtoResponse resp = new NotificationProtoResponse();
        while (true) {
            int tag = cis.readTag();
            if (tag == 0) break;
            int fieldNumber = tag >>> 3;
            switch (fieldNumber) {
                case 1 -> resp.id = cis.readInt64();
                case 2 -> resp.recipientEmail = cis.readString();
                case 3 -> resp.status = cis.readString();
                case 4 -> resp.message = cis.readString();
                case 5 -> resp.timestamp = cis.readInt64();
                default -> cis.skipField(tag);
            }
        }
        return resp;
    }
}
