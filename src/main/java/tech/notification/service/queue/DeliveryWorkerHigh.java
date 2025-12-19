package tech.notification.service.queue;

import io.awspring.cloud.sqs.annotation.SqsListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.worker.priority", havingValue = "HIGH")
public class DeliveryWorkerHigh {

    private final DeliveryHandler handler;

    public DeliveryWorkerHigh(DeliveryHandler handler) {
        this.handler = handler;
    }

    @SqsListener("${app.sqs.deliveryQueueHighName}")
    public void handle(DeliveryMessage message) {
        handler.handle(message);
    }
}