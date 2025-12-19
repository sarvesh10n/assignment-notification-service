package tech.notification.service.channel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tech.notification.enums.Channel;

@Component
public class SmsSenderStub implements ChannelSender {
    private static final Logger log = LoggerFactory.getLogger(SmsSenderStub.class);

    @Override
    public Channel channel() {
        return Channel.SMS;
    }

    @Override
    public void send(DeliveryContext context) {
        log.info("SMS SEND (stub) deliveryId={} destination={} body={}",
                context.deliveryId(), context.destination(), context.body());
    }
}