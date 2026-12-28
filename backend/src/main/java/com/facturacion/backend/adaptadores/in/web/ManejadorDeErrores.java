package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.ReglaDeNegocioException;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Responde los errores con el mensaje para la persona usuaria en «detail» (RNF-12). */
@Slf4j
@RestControllerAdvice
class ManejadorDeErrores extends ResponseEntityExceptionHandler {

	/** Con 409, la persona usuaria puede confirmar la operación. */
	@ExceptionHandler
	ProblemDetail reglaDeNegocio(ReglaDeNegocioException error) {
		return ProblemDetail.forStatusAndDetail(
				error.isConfirmable() ? HttpStatus.CONFLICT : HttpStatus.UNPROCESSABLE_CONTENT, error.getMessage());
	}

	@ExceptionHandler
	ProblemDetail noEncontrado(NoEncontradoException error) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, error.getMessage());
	}

	@ExceptionHandler
	ProblemDetail inesperado(Exception error) {
		log.error("Error inesperado", error);
		return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
				"No se pudo completar la operación. Volvé a intentar y, si sigue fallando, avisá al responsable técnico.");
	}
}
