package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.model.TipoUsuario;

public record TokenResponse(String token, String tipoToken, long expiraEm, TipoUsuario perfil) { }