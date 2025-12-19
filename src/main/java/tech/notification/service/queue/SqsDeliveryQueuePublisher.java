package tech.notification.service.queue;

import io.awspring.cloud.sqs.operations.SqsTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class SqsDeliveryQueuePublisher implements DeliveryQueuePublisher {

    private final SqsTemplate sqsTemplate;
    private final String defaultQueueName;

    public SqsDeliveryQueuePublisher(
            SqsTemplate sqsTemplate,
            @Value("${app.sqs.deliveryQueueName}") String defaultQueueName
    ) {
        this.sqsTemplate = sqsTemplate;
        this.defaultQueueName = defaultQueueName;
    }

    @Override
    public void send(DeliveryMessage message) {
        sendToQueue(defaultQueueName, message);
    }

    @Override
    public void sendWithDelay(DeliveryMessage message, Duration delay) {
        sendToQueueWithDelay(defaultQueueName, message, delay);
    }

    @Override
    public void sendToQueue(String queueName, DeliveryMessage message) {
        sendToQueueWithDelay(queueName, message, Duration.ZERO);
    }

    @Override
    public void sendToQueueWithDelay(String queueName, DeliveryMessage message, Duration delay) {
        if (queueName == null || queueName.isBlank()) {
            throw new IllegalArgumentException("queueName must be set");
        }
        long seconds = Math.min(900, Math.max(0, delay.toSeconds())); // SQS max delay is 15 minutes
        sqsTemplate.send(to -> to.queue(queueName).payload(message).delaySeconds((int) seconds));
    }
}