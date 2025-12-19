package tech.notification.service.queue;

import java.time.Duration;

public interface DeliveryQueuePublisher {

    void send(DeliveryMessage message);

    void sendWithDelay(DeliveryMessage message, Duration delay);

    void sendToQueue(String queueName, DeliveryMessage message);

    void sendToQueueWithDelay(String queueName, DeliveryMessage message, Duration delay);
}