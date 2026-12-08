package com.sysman.tramites.comun;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Traduce errores a RFC 9457 sin exponer detalles internos (D12). */
@RestControllerAdvice
public class ManejadorErrores extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

	@ExceptionHandler(ValidacionException.class)
	ProblemDetail validacion(ValidacionException e) {
		return problema(HttpStatus.BAD_REQUEST, "Datos inválidos", "La solicitud tiene datos inválidos.",
				e.getErrores());
	}

	@ExceptionHandler(RecursoNoEncontradoException.class)
	ProblemDetail noEncontrado(RecursoNoEncontradoException e) {
		return problema(HttpStatus.NOT_FOUND, "No encontrado", e.getMessage(), null);
	}

	@ExceptionHandler(ConflictoException.class)
	ProblemDetail conflicto(ConflictoException e) {
		return problema(HttpStatus.CONFLICT, e.getTitulo(), e.getMessage(), null);
	}

	@ExceptionHandler(ObjectOptimisticLockingFailureException.class)
	ProblemDetail concurrencia(ObjectOptimisticLockingFailureException e) {
		return problema(HttpStatus.CONFLICT, "La solicitud cambió de estado",
				"Otra persona modificó la solicitud. Recargue para ver el estado actual.", null);
	}

	@ExceptionHandler(NoAutenticadoException.class)
	ProblemDetail noAutenticado(NoAutenticadoException e) {
		return problema(HttpStatus.UNAUTHORIZED, e.getTitulo(), e.getMessage(), null);
	}

	@ExceptionHandler(Exception.class)
	ProblemDetail inesperado(Exception e) {
		log.error("Error no controlado", e);
		return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno",
				"Ocurrió un error inesperado. Intente de nuevo más tarde.", null);
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<ErrorCampo> errores = ex.getBindingResult()
			.getFieldErrors()
			.stream()
			.map(error -> new ErrorCampo(error.getField(), error.getDefaultMessage()))
			.toList();
		return ResponseEntity.badRequest()
			.body(problema(HttpStatus.BAD_REQUEST, "Datos inválidos", "La solicitud tiene datos inválidos.", errores));
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return ResponseEntity.badRequest()
			.body(problema(HttpStatus.BAD_REQUEST, "Cuerpo inválido",
					"El contenido enviado no tiene el formato esperado.", null));
	}

	@Override
	protected ResponseEntity<Object> handleMissingServletRequestPart(MissingServletRequestPartException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return ResponseEntity.badRequest()
			.body(problema(HttpStatus.BAD_REQUEST, "Datos inválidos", "Falta una parte del formulario.",
					List.of(new ErrorCampo(ex.getRequestPartName(), "Este dato es obligatorio."))));
	}

	@Override
	protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
			.body(problema(HttpStatus.CONTENT_TOO_LARGE, "Archivo demasiado grande",
					"Los soportes superan el tamaño permitido: máximo 5 MB por archivo.",
					List.of(new ErrorCampo("anexos", "Cada soporte puede pesar máximo 5 MB."))));
	}

	private static ProblemDetail problema(HttpStatus estado, String titulo, String detalle, List<ErrorCampo> errores) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
		problema.setTitle(titulo);
		if (errores != null && !errores.isEmpty()) {
			problema.setProperty("errores", errores);
		}
		return problema;
	}

}