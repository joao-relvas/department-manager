package io.github.joaorelvas.dms.exceptions;

import org.springframework.http.HttpStatus;

public enum ErrorMessage {

	// 400 — pedido inválido
	INVALID_REQUEST("%s", 1000, HttpStatus.BAD_REQUEST),
	PERSON_NAME_NOT_VALID("O nome da pessoa especificado não é válido.", 1002, HttpStatus.BAD_REQUEST),
	INVALID_PERSON_TYPE("Tipo de pessoa inválido para esta operação: %s", 1010, HttpStatus.BAD_REQUEST),
	INVALID_GRADE("A nota deve estar entre 0 e 20.", 1011, HttpStatus.BAD_REQUEST),
	INVALID_FILE("Ficheiro inválido: %s", 1012, HttpStatus.BAD_REQUEST),
	EVALUATION_DATE_TAKEN("Já existe uma avaliação neste dia para esta UC.", 1013, HttpStatus.BAD_REQUEST),

	// 401 / 403 — autenticação e autorização
	INVALID_CREDENTIALS("Identificador ou palavra-passe inválidos.", 2001, HttpStatus.UNAUTHORIZED),
	TOO_MANY_ATTEMPTS("Demasiadas tentativas falhadas. Tente novamente dentro de %s minutos.", 2002, HttpStatus.TOO_MANY_REQUESTS),
	ACCESS_DENIED("Não tem permissão para realizar esta operação.", 2003, HttpStatus.FORBIDDEN),

	// 404 — não encontrado
	NO_SUCH_PERSON("Não existe nenhuma pessoa com o ID %s", 1001, HttpStatus.NOT_FOUND),
	NO_SUCH_COURSE("Não existe nenhum curso com o ID %s", 1004, HttpStatus.NOT_FOUND),
	NO_SUCH_UC("Não existe nenhuma UC com o ID %s", 1005, HttpStatus.NOT_FOUND),
	NO_SUCH_EVALUATION("Não existe nenhuma avaliação com o ID %s", 1006, HttpStatus.NOT_FOUND),
	NO_SUCH_GROUP("Não existe nenhum grupo com o ID %s", 1007, HttpStatus.NOT_FOUND),
	NO_SUCH_SUBMISSION("Não existe nenhuma submissão com o ID %s", 1008, HttpStatus.NOT_FOUND),
	NO_SUCH_RESOURCE("Não existe nenhum recurso com o ID %s", 1009, HttpStatus.NOT_FOUND),
	NO_SUCH_REVISION("Não existe nenhum pedido de revisão com o ID %s", 1014, HttpStatus.NOT_FOUND),
	NO_SUCH_NOTIFICATION("Não existe nenhuma notificação com o ID %s", 1015, HttpStatus.NOT_FOUND),
	NO_SUCH_FILE("O ficheiro pedido não existe.", 1016, HttpStatus.NOT_FOUND),

	// 409 — conflito com o estado atual
	PERSON_ALREADY_EXISTS("Já existe uma pessoa com o identificador %s", 1003, HttpStatus.CONFLICT),
	COURSE_ALREADY_EXISTS("Já existe um curso com o código %s", 1017, HttpStatus.CONFLICT),
	CONFLICT("%s", 1018, HttpStatus.CONFLICT);

	private final String label;
	private final int code;
	private final HttpStatus status;

	ErrorMessage(String label, int code, HttpStatus status) {
		this.label = label;
		this.code = code;
		this.status = status;
	}

	public String getLabel() {
		return this.label;
	}

	public int getCode() {
		return this.code;
	}

	public HttpStatus getStatus() {
		return this.status;
	}
}
