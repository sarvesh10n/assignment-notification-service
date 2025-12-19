package tech.notification.service.recurring;

import org.springframework.stereotype.Service;
import tech.notification.persistence.repository.SegmentMemberRepository;

import java.util.List;
import java.util.UUID;

@Service
public class DbSegmentResolver implements SegmentResolver {

    private final SegmentMemberRepository segmentMemberRepository;

    public DbSegmentResolver(SegmentMemberRepository segmentMemberRepository) {
        this.segmentMemberRepository = segmentMemberRepository;
    }

    @Override
    public List<UUID> resolveUserIds(String segmentKey, int cap) {
        return segmentMemberRepository.findUserIdsBySegmentKeyCapped(segmentKey, cap);
    }
}