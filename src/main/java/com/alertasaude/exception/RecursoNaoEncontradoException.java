package com.alertasaude.exception;

/** Lançada quando um recurso pedido não existe*/
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
