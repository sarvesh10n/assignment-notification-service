package tech.notification.service.queue;

import io.awspring.cloud.sqs.annotation.SqsListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.worker.priority", havingValue = "NORMAL", matchIfMissing = true)
public class DeliveryWorkerNormal {

    private final DeliveryHandler handler;

    public DeliveryWorkerNormal(DeliveryHandler handler) {
        this.handler = handler;
    }

    @SqsListener("${app.sqs.deliveryQueueName}")
    public void handle(DeliveryMessage message) {
        handler.handle(message);
    }
}