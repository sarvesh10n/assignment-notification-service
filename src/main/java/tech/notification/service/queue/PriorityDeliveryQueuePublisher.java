package tech.notification.service.queue;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tech.notification.enums.Priority;

import java.time.Duration;

@Component
public class PriorityDeliveryQueuePublisher {

    private final DeliveryQueuePublisher publisher;

    private final String highQueueName;
    private final String normalQueueName;
    private final String lowQueueName;

    public PriorityDeliveryQueuePublisher(
            DeliveryQueuePublisher publisher,
            @Value("${app.sqs.deliveryQueueHighName:}") String highQueueName,
            @Value("${app.sqs.deliveryQueueName}") String normalQueueName,
            @Value("${app.sqs.deliveryQueueLowName:}") String lowQueueName
    ) {
        this.publisher = publisher;
        this.highQueueName = highQueueName;
        this.normalQueueName = normalQueueName;
        this.lowQueueName = lowQueueName;
    }

    public void send(Priority priority, DeliveryMessage message) {
        publisher.sendToQueue(queueFor(priority), message);
    }

    public void sendWithDelay(Priority priority, DeliveryMessage message, Duration delay) {
        publisher.sendToQueueWithDelay(queueFor(priority), message, delay);
    }

    private String queueFor(Priority priority) {
        return switch (priority) {
            case HIGH -> (highQueueName == null || highQueueName.isBlank()) ? normalQueueName : highQueueName;
            case LOW -> (lowQueueName == null || lowQueueName.isBlank()) ? normalQueueName : lowQueueName;
            case NORMAL -> normalQueueName;
        };
    }
}