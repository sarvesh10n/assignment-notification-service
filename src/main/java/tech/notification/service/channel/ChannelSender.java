package tech.notification.service.channel;

import tech.notification.enums.Channel;

public interface ChannelSender {
    Channel channel();
    void send(DeliveryContext context);
}