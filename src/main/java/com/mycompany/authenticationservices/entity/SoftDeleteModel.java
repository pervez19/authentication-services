package com.mycompany.authenticationservices.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

/**
 * For records that are never really deleted: "delete" only marks them,
 * so history and audit logs keep pointing at a real row.
 */
@Getter
@Setter
@MappedSuperclass
public abstract class SoftDeleteModel<U> extends AuditModel<U> {

    @Column(name = "is_deleted", nullable = false)
    private Boolean isDeleted = false;

    @Column(name = "deleted_by")
    private U deletedBy;

    @Column(name = "deleted_at")
    private Long deletedAt;

    /** Optimistic locking: an update based on an old copy of the row fails instead of overwriting newer data. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public void markDeleted(U deletedBy) {
        this.isDeleted = true;
        this.deletedBy = deletedBy;
        this.deletedAt = System.currentTimeMillis();
    }
}
