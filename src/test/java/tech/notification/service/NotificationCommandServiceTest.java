package tech.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import tech.notification.api.dto.SendNotificationRequest;
import tech.notification.enums.Channel;
import tech.notification.enums.Priority;
import tech.notification.persistence.entity.NotificationTemplateEntity;
import tech.notification.persistence.entity.UserEndpointEntity;
import tech.notification.persistence.repository.NotificationDeliveryRepository;
import tech.notification.persistence.repository.NotificationRepository;
import tech.notification.persistence.repository.NotificationTemplateRepository;
import tech.notification.persistence.repository.UserEndpointRepository;
import tech.notification.service.queue.PriorityDeliveryQueuePublisher;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationCommandServiceTest {

    @Test
    void createNotification_missingTemplate_throwsValidation() {
        NotificationTemplateRepository templateRepo = mock(NotificationTemplateRepository.class);
        UserEndpointRepository endpointRepo = mock(UserEndpointRepository.class);
        NotificationRepository notificationRepo = mock(NotificationRepository.class);
        NotificationDeliveryRepository deliveryRepo = mock(NotificationDeliveryRepository.class);
        PriorityDeliveryQueuePublisher publisher = mock(PriorityDeliveryQueuePublisher.class);

        TemplateVariableRules rules = new TemplateVariableRules();

        UUID userId = UUID.randomUUID();

        when(templateRepo.findByTemplateKeyAndChannelAndActiveTrue("welcome", Channel.EMAIL))
                .thenReturn(Optional.empty());

        UserEndpointEntity endpoint = new UserEndpointEntity();
        endpoint.setUserId(userId);
        endpoint.setChannel(Channel.EMAIL);
        endpoint.setEnabled(true);
        endpoint.setDestination("destination-placeholder");
        when(endpointRepo.findByUserIdAndChannelAndEnabledTrue(userId, Channel.EMAIL))
                .thenReturn(Optional.of(endpoint));

        NotificationCommandService svc = new NotificationCommandService(
                templateRepo, endpointRepo, notificationRepo, deliveryRepo, rules, new ObjectMapper(), publisher
        );

        SendNotificationRequest req = new SendNotificationRequest(
                userId,
                "welcome",
                List.of(Channel.EMAIL),
                Priority.NORMAL,
                Map.of("firstName", "A"),
                null
        );

        assertThatThrownBy(() -> svc.createNotification(req))
                .isInstanceOf(ValidationException.class);

        verifyNoInteractions(notificationRepo);
        verifyNoInteractions(deliveryRepo);
        verifyNoInteractions(publisher);
    }

    @Test
    void createNotification_happyPath_publishesForEachChannel() {
        NotificationTemplateRepository templateRepo = mock(NotificationTemplateRepository.class);
        UserEndpointRepository endpointRepo = mock(UserEndpointRepository.class);
        NotificationRepository notificationRepo = mock(NotificationRepository.class);
        NotificationDeliveryRepository deliveryRepo = mock(NotificationDeliveryRepository.class);
        PriorityDeliveryQueuePublisher publisher = mock(PriorityDeliveryQueuePublisher.class);

        TemplateVariableRules rules = new TemplateVariableRules();

        UUID userId = UUID.randomUUID();

        NotificationTemplateEntity emailTemplate = new NotificationTemplateEntity();
        emailTemplate.setTemplateKey("welcome");
        emailTemplate.setChannel(Channel.EMAIL);
        emailTemplate.setActive(true);
        emailTemplate.setRequiredVariablesJson("[\"firstName\"]");

        when(templateRepo.findByTemplateKeyAndChannelAndActiveTrue("welcome", Channel.EMAIL))
                .thenReturn(Optional.of(emailTemplate));
        when(templateRepo.findByTemplateKeyAndChannelAndActiveTrue("welcome", Channel.SMS))
                .thenReturn(Optional.of(emailTemplate)); // ok for test

        UserEndpointEntity emailEndpoint = new UserEndpointEntity();
        emailEndpoint.setUserId(userId);
        emailEndpoint.setChannel(Channel.EMAIL);
        emailEndpoint.setEnabled(true);
        emailEndpoint.setDestination("destination-placeholder-email");

        UserEndpointEntity smsEndpoint = new UserEndpointEntity();
        smsEndpoint.setUserId(userId);
        smsEndpoint.setChannel(Channel.SMS);
        smsEndpoint.setEnabled(true);
        smsEndpoint.setDestination("destination-placeholder-sms");

        when(endpointRepo.findByUserIdAndChannelAndEnabledTrue(userId, Channel.EMAIL))
                .thenReturn(Optional.of(emailEndpoint));
        when(endpointRepo.findByUserIdAndChannelAndEnabledTrue(userId, Channel.SMS))
                .thenReturn(Optional.of(smsEndpoint));

        NotificationCommandService svc = new NotificationCommandService(
                templateRepo, endpointRepo, notificationRepo, deliveryRepo, rules, new ObjectMapper(), publisher
        );

        SendNotificationRequest req = new SendNotificationRequest(
                userId,
                "welcome",
                List.of(Channel.EMAIL, Channel.SMS),
                Priority.HIGH,
                Map.of("firstName", "A"),
                null
        );

        svc.createNotification(req);

        verify(notificationRepo, times(1)).save(any());
        verify(deliveryRepo, times(2)).save(any());

        ArgumentCaptor<Priority> prioCaptor = ArgumentCaptor.forClass(Priority.class);
        verify(publisher, times(2)).send(prioCaptor.capture(), any());
        assertThat(prioCaptor.getAllValues()).containsOnly(Priority.HIGH);
    }
}