package com.psr.service;

import com.psr.entity.AdminAudit;
import com.psr.repository.AdminAuditRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminAuditService {
    private final AdminAuditRepository repository;
    public AdminAuditService(AdminAuditRepository repository) { this.repository = repository; }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Authentication actor, String action, long targetId) {
        if (actor == null || !actor.getName().matches("ADMIN_[1-9][0-9]*"))
            throw new IllegalArgumentException("Invalid administrator identity.");
        repository.save(new AdminAudit(actor.getName(), action, targetId));
    }

    public record Entry(long id, String actor, String action, long targetId, LocalDateTime recordedAt) { }
    public List<Entry> recent() {
        return repository.findAll(PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "id")))
            .stream().map(a -> new Entry(a.getId(), a.getActor(), a.getAction(), a.getTargetId(), a.getRecordedAt())).toList();
    }
}
