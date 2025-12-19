package tech.notification.persistence.entity;

import jakarta.persistence.*;
import tech.notification.enums.Channel;

@Entity
@Table(name = "notification_templates",
        uniqueConstraints = @UniqueConstraint(name = "uq_template_key_channel", columnNames = {"template_key", "channel"}))
public class NotificationTemplateEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "template_key", nullable = false, length = 200)
    private String templateKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 50)
    private Channel channel;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "subject_template")
    private String subjectTemplate;

    @Column(name = "title_template")
    private String titleTemplate;

    @Column(name = "body_template", nullable = false)
    private String bodyTemplate;

    /**
     * JSON array of strings in Postgres (jsonb). Nullable.
     */
    @Column(name = "required_variables", columnDefinition = "jsonb")
    private String requiredVariablesJson;

    public Long getId() { return id; }
    public String getTemplateKey() { return templateKey; }
    public Channel getChannel() { return channel; }
    public boolean isActive() { return active; }
    public String getSubjectTemplate() { return subjectTemplate; }
    public String getTitleTemplate() { return titleTemplate; }
    public String getBodyTemplate() { return bodyTemplate; }
    public String getRequiredVariablesJson() { return requiredVariablesJson; }

    public void setTemplateKey(String templateKey) { this.templateKey = templateKey; }
    public void setChannel(Channel channel) { this.channel = channel; }
    public void setActive(boolean active) { this.active = active; }
    public void setSubjectTemplate(String subjectTemplate) { this.subjectTemplate = subjectTemplate; }
    public void setTitleTemplate(String titleTemplate) { this.titleTemplate = titleTemplate; }
    public void setBodyTemplate(String bodyTemplate) { this.bodyTemplate = bodyTemplate; }
    public void setRequiredVariablesJson(String requiredVariablesJson) { this.requiredVariablesJson = requiredVariablesJson; }
}
