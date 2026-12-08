package com.sysman.tramites.seguridad;

import java.io.Serial;
import java.util.Collection;
import java.util.List;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.sysman.tramites.usuario.Rol;
import com.sysman.tramites.usuario.Usuario;

/** Identidad de la sesión: es la única fuente de identidad y rol del usuario (FR-003). */
public final class UsuarioAutenticado implements UserDetails, CredentialsContainer {

	@Serial
	private static final long serialVersionUID = 1L;

	private final Long id;

	private final String correo;

	private final String nombre;

	private final Rol rol;

	private final boolean activo;

	private String hashContrasena;

	private UsuarioAutenticado(Usuario usuario) {
		this.id = usuario.getId();
		this.correo = usuario.getCorreo();
		this.nombre = usuario.getNombre();
		this.rol = usuario.getRol();
		this.activo = usuario.isActivo();
		this.hashContrasena = usuario.getHashContrasena();
	}

	public static UsuarioAutenticado de(Usuario usuario) {
		return new UsuarioAutenticado(usuario);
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

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
	}

	@Override
	public String getPassword() {
		return hashContrasena;
	}

	@Override
	public String getUsername() {
		return correo;
	}

	@Override
	public boolean isAccountNonExpired() {
		return true;
	}

	@Override
	public boolean isAccountNonLocked() {
		return true;
	}

	@Override
	public boolean isCredentialsNonExpired() {
		return true;
	}

	@Override
	public boolean isEnabled() {
		return activo;
	}

	@Override
	public void eraseCredentials() {
		this.hashContrasena = null;
	}

}