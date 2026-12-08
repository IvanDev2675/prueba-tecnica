package com.sysman.tramites.seguridad;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sysman.tramites.usuario.UsuarioRepository;

@Service
class CargaUsuarios implements UserDetailsService {

	private final UsuarioRepository usuarios;

	CargaUsuarios(UsuarioRepository usuarios) {
		this.usuarios = usuarios;
	}

	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String correo) {
		return usuarios.findByCorreoIgnoreCase(correo.strip())
			.map(UsuarioAutenticado::de)
			.orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
	}

}