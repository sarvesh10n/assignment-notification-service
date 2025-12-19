package tech.notification.api;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import tech.notification.api.dto.CreateBatchJobRequest;
import tech.notification.api.dto.CreateBatchJobResponse;
import tech.notification.service.BatchJobCommandService;

@RestController
@RequestMapping("/api/batch-jobs")
public class BatchJobController {

    private final BatchJobCommandService batchJobCommandService;

    public BatchJobController(BatchJobCommandService batchJobCommandService) {
        this.batchJobCommandService = batchJobCommandService;
    }

    @PostMapping
    public CreateBatchJobResponse create(@Valid @RequestBody CreateBatchJobRequest req) {
        return batchJobCommandService.create(req);
    }

    @PostMapping("/{id}/cancel")
    public void cancel(@PathVariable("id") Long id) {
        batchJobCommandService.cancel(id);
    }
}