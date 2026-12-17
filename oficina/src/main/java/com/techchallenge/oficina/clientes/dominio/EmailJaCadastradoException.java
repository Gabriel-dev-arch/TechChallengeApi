package com.techchallenge.oficina.clientes.dominio;

import com.techchallenge.oficina.shared.excecoes.ConflitoException;

public class EmailJaCadastradoException extends ConflitoException {

	public EmailJaCadastradoException(String email) {
		super("Já existe um cliente cadastrado com o email " + email);
	}
}
