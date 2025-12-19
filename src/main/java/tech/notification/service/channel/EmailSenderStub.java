package tech.notification.service.channel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tech.notification.enums.Channel;

@Component
public class EmailSenderStub implements ChannelSender {
    private static final Logger log = LoggerFactory.getLogger(EmailSenderStub.class);

    @Override
    public Channel channel() {
        return Channel.EMAIL;
    }

    @Override
    public void send(DeliveryContext context) {
        log.info("EMAIL SEND (stub) deliveryId={} destination={} subject={} body={}",
                context.deliveryId(), context.destination(), context.subject(), context.body());
    }
}