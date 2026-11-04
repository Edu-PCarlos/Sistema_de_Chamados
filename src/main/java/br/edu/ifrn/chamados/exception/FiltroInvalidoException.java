package br.edu.ifrn.chamados.exception;

public class FiltroInvalidoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public FiltroInvalidoException(String mensagem) {
        super(mensagem);
    }
}