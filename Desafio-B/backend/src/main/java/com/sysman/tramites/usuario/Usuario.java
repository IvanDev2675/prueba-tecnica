package com.sysman.tramites.usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 254)
	private String correo;

	@Column(nullable = false, length = 120)
	private String nombre;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Rol rol;

	@Column(name = "hash_contrasena", nullable = false, length = 100)
	private String hashContrasena;

	@Column(nullable = false)
	private boolean activo;

	protected Usuario() {
	}

	public Usuario(String correo, String nombre, Rol rol, String hashContrasena) {
		this.correo = correo;
		this.nombre = nombre;
		this.rol = rol;
		this.hashContrasena = hashContrasena;
		this.activo = true;
	}

	public Long getId() {
		return id;
	}

	public String getCorreo() {
		return correo;
	}

	public String getNombre() {
		return nombre;
	}

	public Rol getRol() {
		return rol;
	}

	public String getHashContrasena() {
		return hashContrasena;
	}

	public boolean isActivo() {
		return activo;
	}

}