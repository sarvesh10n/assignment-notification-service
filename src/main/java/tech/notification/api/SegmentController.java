package tech.notification.api;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import tech.notification.api.dto.SegmentMembersResponse;
import tech.notification.api.dto.UpsertSegmentMembersRequest;
import tech.notification.service.SegmentCommandService;

import java.util.UUID;

@RestController
@RequestMapping("/api/segments")
public class SegmentController {

    private final SegmentCommandService segmentCommandService;

    public SegmentController(SegmentCommandService segmentCommandService) {
        this.segmentCommandService = segmentCommandService;
    }

    @PostMapping("/members:upsert")
    public void upsertMembers(@Valid @RequestBody UpsertSegmentMembersRequest req) {
        segmentCommandService.upsertMembers(req);
    }

    @DeleteMapping("/{segmentKey}/members/{userId}")
    public void removeMember(@PathVariable String segmentKey, @PathVariable UUID userId) {
        segmentCommandService.removeMember(segmentKey, userId);
    }

    @GetMapping("/{segmentKey}/members")
    public SegmentMembersResponse listMembers(
            @PathVariable String segmentKey,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return segmentCommandService.listMembers(segmentKey, limit);
    }
}