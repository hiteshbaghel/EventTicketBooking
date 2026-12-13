package com.hitesh.tickets.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** JPA entity mapped to the Flyway-managed audit_logs table. */
@Entity
@Table(name = "audit_logs")
public class AuditLog {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id")
	private Long userId;

	@Column(nullable = false, length = 40)
	private String action;

	@Column(name = "entity_type", nullable = false, length = 20)
	private String entityType;

	@Column(name = "entity_id")
	private Long entityId;

	@Column(name = "request_id", length = 40)
	private String requestId;

	@Column(columnDefinition = "text")
	private String details;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected AuditLog() {
	}

	public AuditLog(
			Long userId,
			String action,
			String entityType,
			Long entityId,
			String requestId,
			String details,
			Instant createdAt) {
		this.userId = userId;
		this.action = action;
		this.entityType = entityType;
		this.entityId = entityId;
		this.requestId = requestId;
		this.details = details;
		this.createdAt = createdAt;
	}

	public Long getId() {
		return id;
	}

	public Long getUserId() {
		return userId;
	}

	public String getAction() {
		return action;
	}

	public String getEntityType() {
		return entityType;
	}

	public Long getEntityId() {
		return entityId;
	}

	public String getRequestId() {
		return requestId;
	}

	public String getDetails() {
		return details;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
