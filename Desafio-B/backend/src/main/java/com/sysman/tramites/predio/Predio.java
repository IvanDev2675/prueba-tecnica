package com.sysman.tramites.predio;

import java.util.HashSet;
import java.util.Set;

import com.sysman.tramites.usuario.Usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "predio")
public class Predio {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "numero_predial", nullable = false, unique = true, length = 30)
	private String numeroPredial;

	@Column(nullable = false, length = 200)
	private String direccion;

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "predio_propietario", joinColumns = @JoinColumn(name = "predio_id"),
			inverseJoinColumns = @JoinColumn(name = "usuario_id"))
	private Set<Usuario> propietarios = new HashSet<>();

	protected Predio() {
	}

	public Predio(String numeroPredial, String direccion) {
		this.numeroPredial = numeroPredial;
		this.direccion = direccion;
	}

	public Long getId() {
		return id;
	}

	public String getNumeroPredial() {
		return numeroPredial;
	}

	public String getDireccion() {
		return direccion;
	}

}