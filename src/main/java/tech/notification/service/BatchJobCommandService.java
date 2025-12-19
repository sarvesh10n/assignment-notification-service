package tech.notification.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.notification.api.dto.CreateBatchJobRequest;
import tech.notification.api.dto.CreateBatchJobResponse;
import tech.notification.enums.BatchJobStatus;
import tech.notification.persistence.entity.BatchJobEntity;
import tech.notification.persistence.repository.BatchJobRepository;

import java.time.Instant;

@Service
public class BatchJobCommandService {

    private final BatchJobRepository batchJobRepository;

    public BatchJobCommandService(BatchJobRepository batchJobRepository) {
        this.batchJobRepository = batchJobRepository;
    }

    @Transactional
    public CreateBatchJobResponse create(CreateBatchJobRequest req) {
        Instant now = Instant.now();

        BatchJobEntity e = new BatchJobEntity();
        e.setName(req.name());
        e.setStatus(BatchJobStatus.PENDING.name());
        e.setSegmentKey(req.segmentKey());
        e.setCap(req.cap());
        e.setTemplateKey(req.templateKey());
        e.setPriority(req.priority());
        e.setVariableNames(req.variableNames());
        e.setScheduledAt(req.scheduledAt());
        e.setStartedAt(null);
        e.setCompletedAt(null);
        e.setLastError(null);
        e.setCreatedAt(now);
        e.setUpdatedAt(now);

        batchJobRepository.save(e);
        return new CreateBatchJobResponse(e.getId());
    }

    @Transactional
    public void cancel(Long id) {
        BatchJobEntity e = batchJobRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("BatchJob not found"));
        if (BatchJobStatus.COMPLETED.name().equals(e.getStatus())) return;
        e.setStatus(BatchJobStatus.CANCELLED.name());
        e.setUpdatedAt(Instant.now());
        batchJobRepository.save(e);
    }
}