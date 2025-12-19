package tech.notification.service.channel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tech.notification.enums.Channel;

@Component
public class PushSenderStub implements ChannelSender {
    private static final Logger log = LoggerFactory.getLogger(PushSenderStub.class);

    @Override
    public Channel channel() {
        return Channel.PUSH;
    }

    @Override
    public void send(DeliveryContext context) {
        log.info("PUSH SEND (stub) deliveryId={} destination={} title={} body={}",
                context.deliveryId(), context.destination(), context.title(), context.body());
    }
}