package ru.unievents.messaging.broker;

import ru.unievents.messaging.contract.DeadLetterMessage;
import ru.unievents.messaging.contract.RegistrationEventEnvelope;

import java.util.List;
import java.util.function.Consumer;

public interface EventBroker {
    void publish(String topic, RegistrationEventEnvelope envelope);
    void subscribe(String topic, Consumer<RegistrationEventEnvelope> consumer);
    int drain(String topic);
    void setConsumerAvailable(boolean available);
    boolean isConsumerAvailable();
    int getPendingCount(String topic);
    List<DeadLetterMessage> getDeadLetterQueue();
    void clear();
}
