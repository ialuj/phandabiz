package com.phandabiz.phandabiz_api.store;

import java.time.Instant;
import java.util.UUID;

import com.phandabiz.phandabiz_api.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "stores")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Store {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "owner_id", nullable = false, unique = true)
	private User owner;

	@Column(nullable = false, length = 120)
	private String name;

	private String description;

	@Column(nullable = false, length = 60)
	private String category;

	@Column(nullable = false, length = 20)
	private String whatsapp;

	@Column(nullable = false, length = 150)
	private String location;

	@Column(nullable = false)
	private boolean verified;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@PrePersist
	void prePersist() {
		if (createdAt == null)
			createdAt = Instant.now();
	}
}
