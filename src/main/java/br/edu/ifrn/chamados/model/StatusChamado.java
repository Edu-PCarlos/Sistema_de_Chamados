package br.edu.ifrn.chamados.model;

public enum StatusChamado {
    ABERTO,
    EM_ATENDIMENTO,
    RESOLVIDO,
    CANCELADO;

    public boolean podeIrPara(StatusChamado destino) {
        return switch (this) {
            case ABERTO -> destino == EM_ATENDIMENTO || destino == CANCELADO;
            case EM_ATENDIMENTO -> destino == RESOLVIDO;
            case RESOLVIDO, CANCELADO -> false;
        };
    }

    public boolean estaFinalizado() {
        return this == RESOLVIDO || this == CANCELADO;
    }
}
