package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.model.TipoUsuario;

public record TokenResponse(String token, String tipo, long expiraEm, TipoUsuario perfil, String email) { }