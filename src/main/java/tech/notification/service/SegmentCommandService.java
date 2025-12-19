package tech.notification.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.notification.api.dto.SegmentMembersResponse;
import tech.notification.api.dto.UpsertSegmentMembersRequest;
import tech.notification.persistence.repository.SegmentMemberRepository;

import java.util.List;
import java.util.UUID;

@Service
public class SegmentCommandService {

    private final SegmentMemberRepository segmentMemberRepository;

    public SegmentCommandService(SegmentMemberRepository segmentMemberRepository) {
        this.segmentMemberRepository = segmentMemberRepository;
    }

    @Transactional
    public void upsertMembers(UpsertSegmentMembersRequest req) {
        for (UUID userId : req.userIds()) {
            segmentMemberRepository.insertIgnore(req.segmentKey(), userId);
        }
    }

    @Transactional
    public void removeMember(String segmentKey, UUID userId) {
        segmentMemberRepository.deleteMember(segmentKey, userId);
    }

    @Transactional(readOnly = true)
    public SegmentMembersResponse listMembers(String segmentKey, int limit) {
        List<UUID> userIds = segmentMemberRepository.findUserIdsBySegmentKeyCapped(segmentKey, limit);
        return new SegmentMembersResponse(segmentKey, userIds, userIds.size());
    }
}