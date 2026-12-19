package com.travel.invoicing.exception;

import com.travel.invoicing.model.TransactionType;
import com.travel.invoicing.model.metadata.TransactionMetadata;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.InvalidTypeIdException;
import tools.jackson.databind.json.JsonMapper;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Set;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    static final String INVALID_CONTENT = "Invalid request content.";
    static final String UNREADABLE_BODY = "Failed to read request.";

    private static final String TYPE_PROPERTY = "type";

    private static final String METADATA_PROPERTY = "metadata";

    private static final Set<String> UNSTORABLE_TEXT_SQL_STATES = Set.of("22P05", "22021");

    private static final Comparator<ValidationErrorDetail> ERROR_ORDER = Comparator.comparing(
                    ValidationErrorDetail::field, Comparator.nullsFirst(Comparator.naturalOrder()))
            .thenComparing(ValidationErrorDetail::detail);

    private final JsonMapper jsonMapper;

    public GlobalExceptionHandler(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    private static ValidationErrorDetail toErrorDetail(ObjectError error) {
        String field = error instanceof FieldError fieldError ? fieldError.getField() : null;
        return new ValidationErrorDetail(field, error.getDefaultMessage());
    }

    private static String fieldPath(DatabindException ex) {
        StringBuilder path = new StringBuilder();
        if (startsInsideMetadata(ex)) {
            path.append(METADATA_PROPERTY);
        }
        for (JacksonException.Reference reference : ex.getPath()) {
            if (reference.getPropertyName() != null) {
                path.append(path.isEmpty() ? "" : ".").append(reference.getPropertyName());
            } else if (reference.getIndex() >= 0) {
                path.append('[').append(reference.getIndex()).append(']');
            }
        }
        return path.toString();
    }

    private static boolean startsInsideMetadata(DatabindException ex) {
        Object from = ex.getPath().getFirst().from();
        Class<?> owner = from instanceof Class<?> type ? type : from == null ? null : from.getClass();
        return owner != null && TransactionMetadata.class.isAssignableFrom(owner);
    }

    private static String sqlState(Throwable ex) {
        SQLException sqlException = findCause(ex, SQLException.class);
        return sqlException == null ? null : sqlException.getSQLState();
    }

    private static <T extends Throwable> T findCause(Throwable ex, Class<T> type) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (type.isInstance(cause)) {
                return type.cast(cause);
            }
        }
        return null;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleInvalidContent(MethodArgumentNotValidException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, INVALID_CONTENT);
        problem.setProperty(
                "errors",
                ex.getBindingResult().getAllErrors().stream()
                        .map(GlobalExceptionHandler::toErrorDetail)
                        .sorted(ERROR_ORDER)
                        .toList());
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail handleUnreadableBody(HttpMessageNotReadableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, describe(ex));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DuplicateTransactionException.class)
    ProblemDetail handleDuplicateTransaction(DuplicateTransactionException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setProperty("existing_id", ex.getExistingId());
        return problem;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        String sqlState = sqlState(ex);
        if (sqlState == null || !UNSTORABLE_TEXT_SQL_STATES.contains(sqlState)) {
            throw ex;
        }
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Request contains a NUL character, which cannot be stored.");
    }

    private String describe(HttpMessageNotReadableException ex) {
        DatabindException databindException = findCause(ex, DatabindException.class);
        if (databindException instanceof InvalidTypeIdException) {
            return invalidEnumValue(TYPE_PROPERTY, TransactionType.class);
        }
        if (databindException == null || databindException.getPath().isEmpty()) {
            return UNREADABLE_BODY;
        }
        String field = fieldPath(databindException);
        if (databindException instanceof InvalidFormatException invalidFormat
                && invalidFormat.getTargetType().isEnum()) {
            return invalidEnumValue(field, invalidFormat.getTargetType());
        }
        return "Invalid value for '%s'.".formatted(field);
    }

    private String invalidEnumValue(String field, Class<?> enumType) {
        String accepted = Arrays.stream(enumType.getEnumConstants())
                .map(constant -> jsonMapper.convertValue(constant, String.class))
                .collect(Collectors.joining(", "));
        return "Invalid value for '%s': must be one of %s.".formatted(field, accepted);
    }
}
