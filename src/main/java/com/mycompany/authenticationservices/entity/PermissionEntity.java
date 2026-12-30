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
public class PermissionEntity extends SoftDeleteModel<Long> implements Serializable {

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	private Long id;
	// NULL = shared: every account sees it and can give it to its roles, none can change it. Otherwise the owning account.
	@Column(name = "account_id")
	private String accountId;
	private String name;
	private String value;
	private String description;
	private String url;
}
