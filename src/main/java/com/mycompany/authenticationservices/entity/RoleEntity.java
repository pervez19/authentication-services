package com.mycompany.authenticationservices.entity;

import com.mycompany.authenticationservices.enums.RoleEnum;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.annotations.Cache;
import lombok.experimental.Accessors;
import org.hibernate.annotations.CacheConcurrencyStrategy;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

@Data
@Entity(name = "role")
@Accessors(chain = true)
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class RoleEntity extends SoftDeleteModel<Long> implements Serializable {

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	private Long id;

	// NULL = shared (Super Admin, Admin): every account can assign it, none can change it. Otherwise the owning account.
	@Column(name = "account_id")
	private String accountId;

	private String name;

	// Set by the server, never by a client: ROLE_CUSTOM for every role an account creates.
	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(length = 150)
	private RoleEnum code;

	private String description;

	@Column(name = "welcome_page_url")
	private String welcomePageURL;

	@ManyToMany(cascade = { CascadeType.DETACH, CascadeType.REFRESH }, fetch = FetchType.EAGER)
	@JoinTable(name = "Role_Permission",
			joinColumns = { @JoinColumn(name = "role_id", updatable = true) },
			inverseJoinColumns = { @JoinColumn(name = "permission_id", updatable = true) })
	private Set<PermissionEntity> permissions = new HashSet<>();


	// true for the shared Super Admin and Admin roles: they get every new permission.
	@Column(name = "is_default", nullable = false)
	private Boolean isDefault = false;
}
