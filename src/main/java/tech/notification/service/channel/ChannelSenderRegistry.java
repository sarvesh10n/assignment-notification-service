package tech.notification.service.channel;

import tech.notification.enums.Channel;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class ChannelSenderRegistry {
    private final Map<Channel, ChannelSender> senders = new EnumMap<>(Channel.class);

    public ChannelSenderRegistry(List<ChannelSender> senderBeans) {
        for (ChannelSender sender : senderBeans) {
            senders.put(sender.channel(), sender);
        }
    }

    public ChannelSender senderFor(Channel channel) {
        ChannelSender sender = senders.get(channel);
        if (sender == null) {
            throw new IllegalStateException("No ChannelSender registered for channel: " + channel);
        }
        return sender;
    }
}