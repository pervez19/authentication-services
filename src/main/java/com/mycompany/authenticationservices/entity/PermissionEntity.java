package com.mycompany.authenticationservices.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.experimental.Accessors;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serializable;

@Data
@Accessors(chain = true)
@Entity(name = "permission")
@EntityListeners(AuditingEntityListener.class)
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class PermissionEntity extends AuditModel<Long> implements Serializable {

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	private Long id;
	// Owning account. NULL = template: copied into every new account, never used directly.
	@Column(name = "account_id")
	private String accountId;
	private String name;
	private String value;
	private String description;
	private String url;
	@Column(name = "is_deleted")
	private Boolean isDeleted;
}
