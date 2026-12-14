package br.edu.ifrn.chamados.dto;

public record CategoriaResponse(
        Long id,
        String nome,
        String descricao,
        SetorResponse setor
    ) { }