package com.hitesh.tickets.audit;

import com.hitesh.tickets.auth.AuthenticatedUser;
import com.hitesh.tickets.common.RequestIdFilter;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Persists domain audit trail rows correlated to the active user and request ID. */
@Service
public class AuditService {

	private static final Logger log = LoggerFactory.getLogger(AuditService.class);

	private final AuditLogRepository auditLogRepository;
	private final Clock clock;

	public AuditService(AuditLogRepository auditLogRepository, Clock clock) {
		this.auditLogRepository = auditLogRepository;
		this.clock = clock;
	}

	/** Records an audit row using the authenticated principal from SecurityContext, if present. */
	@Transactional
	public void record(String action, String entityType, Long entityId, String details) {
		record(currentUserId(), action, entityType, entityId, details);
	}

	/** Records an audit row for an explicit actor ID within the caller's transaction. */
	@Transactional
	public void record(Long userId, String action, String entityType, Long entityId, String details) {
		String requestId = RequestIdFilter.currentOrGenerate();
		auditLogRepository.save(new AuditLog(
			userId,
			action,
			entityType,
			entityId,
			requestId,
			details,
			clock.instant()));
		log.info(
			"audit action={} entityType={} entityId={} userId={} requestId={}",
			action,
			entityType,
			entityId,
			userId,
			requestId);
	}

	private Long currentUserId() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
			return user.id();
		}
		return null;
	}

}
