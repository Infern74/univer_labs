package ru.unievents.notifications.infrastructure.grpc;

import com.google.protobuf.CodedInputStream;
import com.google.protobuf.CodedOutputStream;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class NotificationProtoRequest {
    private long eventId;
    private String recipientEmail = "";
    private String studentName = "";
    private String eventTitle = "";
    private String ticketNumber = "";
    private String idempotencyKey = "";
    private String requestId = "";

    public NotificationProtoRequest() {}

    public NotificationProtoRequest(long eventId, String recipientEmail, String studentName, String eventTitle, String ticketNumber, String idempotencyKey, String requestId) {
        this.eventId = eventId;
        this.recipientEmail = recipientEmail != null ? recipientEmail : "";
        this.studentName = studentName != null ? studentName : "";
        this.eventTitle = eventTitle != null ? eventTitle : "";
        this.ticketNumber = ticketNumber != null ? ticketNumber : "";
        this.idempotencyKey = idempotencyKey != null ? idempotencyKey : "";
        this.requestId = requestId != null ? requestId : "";
    }

    public long getEventId() { return eventId; }
    public String getRecipientEmail() { return recipientEmail; }
    public String getStudentName() { return studentName; }
    public String getEventTitle() { return eventTitle; }
    public String getTicketNumber() { return ticketNumber; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getRequestId() { return requestId; }

    public byte[] toByteArray() {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            CodedOutputStream cos = CodedOutputStream.newInstance(baos);
            if (eventId != 0) cos.writeInt64(1, eventId);
            if (!recipientEmail.isEmpty()) cos.writeString(2, recipientEmail);
            if (!studentName.isEmpty()) cos.writeString(3, studentName);
            if (!eventTitle.isEmpty()) cos.writeString(4, eventTitle);
            if (!ticketNumber.isEmpty()) cos.writeString(5, ticketNumber);
            if (!idempotencyKey.isEmpty()) cos.writeString(6, idempotencyKey);
            if (!requestId.isEmpty()) cos.writeString(7, requestId);
            cos.flush();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Error encoding NotificationProtoRequest", e);
        }
    }

    public static NotificationProtoRequest parseFrom(InputStream is) throws IOException {
        CodedInputStream cis = CodedInputStream.newInstance(is);
        NotificationProtoRequest req = new NotificationProtoRequest();
        while (true) {
            int tag = cis.readTag();
            if (tag == 0) break;
            int fieldNumber = tag >>> 3;
            switch (fieldNumber) {
                case 1 -> req.eventId = cis.readInt64();
                case 2 -> req.recipientEmail = cis.readString();
                case 3 -> req.studentName = cis.readString();
                case 4 -> req.eventTitle = cis.readString();
                case 5 -> req.ticketNumber = cis.readString();
                case 6 -> req.idempotencyKey = cis.readString();
                case 7 -> req.requestId = cis.readString();
                default -> cis.skipField(tag);
            }
        }
        return req;
    }
}
