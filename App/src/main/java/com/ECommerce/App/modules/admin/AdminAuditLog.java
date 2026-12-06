package com.ECommerce.App.modules.admin;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "admin_audit_log")
public class AdminAuditLog {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private Long actorUserId;

	@Column(nullable = false, length = 254)
	private String actorEmail;

	@Column(nullable = false, length = 48)
	private String action;

	@Column(nullable = false, length = 48)
	private String entityType;

	@Column(nullable = false, length = 64)
	private String entityId;

	@Column(nullable = false, length = 500)
	private String summary;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected AdminAuditLog() {
	}

	public AdminAuditLog(
			Long actorUserId,
			String actorEmail,
			String action,
			String entityType,
			String entityId,
			String summary) {
		this.actorUserId = actorUserId;
		this.actorEmail = actorEmail;
		this.action = action;
		this.entityType = entityType;
		this.entityId = entityId;
		this.summary = summary;
		this.createdAt = Instant.now();
	}

	public Long getId() { return id; }
	public Long getActorUserId() { return actorUserId; }
	public String getActorEmail() { return actorEmail; }
	public String getAction() { return action; }
	public String getEntityType() { return entityType; }
	public String getEntityId() { return entityId; }
	public String getSummary() { return summary; }
	public Instant getCreatedAt() { return createdAt; }
}
