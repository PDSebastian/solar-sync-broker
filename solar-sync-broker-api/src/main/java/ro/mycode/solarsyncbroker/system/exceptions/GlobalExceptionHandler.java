package ro.mycode.solarsyncbroker.system.exceptions;

import com.fasterxml.jackson.databind.JsonMappingException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ro.mycode.solarsyncbroker.battery.exceptions.AccessDeniedExceptions;
import ro.mycode.solarsyncbroker.battery.exceptions.BatteryAlreadyExistsException;
import ro.mycode.solarsyncbroker.battery.exceptions.BatteryNotFoundException;
import ro.mycode.solarsyncbroker.battery.exceptions.BatteryPowerLimitException;
import ro.mycode.solarsyncbroker.battery.exceptions.BatterySocLimitException;
import ro.mycode.solarsyncbroker.financial.exceptions.FinancialTransactionNotFoundException;
import ro.mycode.solarsyncbroker.house.exceptions.HouseAccessDeniedException;
import ro.mycode.solarsyncbroker.house.exceptions.HouseAlreadyExistsException;
import ro.mycode.solarsyncbroker.house.exceptions.HouseNotFoundException;
import ro.mycode.solarsyncbroker.system.constants.ErrorConstants;
import ro.mycode.solarsyncbroker.users.exceptions.AdminAccountCreationException;
import ro.mycode.solarsyncbroker.users.exceptions.UserAlreadyExistsException;
import ro.mycode.solarsyncbroker.users.exceptions.UserNotFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({
            UserNotFoundException.class,
            BatteryNotFoundException.class,
            HouseNotFoundException.class,
            FinancialTransactionNotFoundException.class
    })
    public ResponseEntity<ApiErrorResponse> handleNotFoundExceptions(RuntimeException e,
                                                                     HttpServletRequest request) {
        return buildResponse(HttpStatus.NOT_FOUND, e.getMessage(), request);
    }

    @ExceptionHandler({
            UserAlreadyExistsException.class,
            BatteryAlreadyExistsException.class,
            HouseAlreadyExistsException.class
    })
    public ResponseEntity<ApiErrorResponse> handleAlreadyExistsExceptions(RuntimeException e,
                                                                          HttpServletRequest request) {
        return buildResponse(HttpStatus.CONFLICT, e.getMessage(), request);
    }

    @ExceptionHandler({
            AccessDeniedExceptions.class,
            HouseAccessDeniedException.class
    })
    public ResponseEntity<ApiErrorResponse> handleAccessDeniedExceptions(RuntimeException e,
                                                                         HttpServletRequest request) {
        return buildResponse(HttpStatus.FORBIDDEN, e.getMessage(), request);
    }

    @ExceptionHandler({
            BatteryPowerLimitException.class,
            BatterySocLimitException.class,
            AdminAccountCreationException.class
    })
    public ResponseEntity<ApiErrorResponse> handleBadRequestExceptions(RuntimeException e,
                                                                       HttpServletRequest request) {
        return buildResponse(HttpStatus.BAD_REQUEST, e.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationExceptions(MethodArgumentNotValidException e,
                                                                       HttpServletRequest request) {
        FieldError error = e.getBindingResult().getFieldErrors().get(0);
        return buildResponse(HttpStatus.BAD_REQUEST, error.getField() + ": " + error.getDefaultMessage(), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableBody(HttpMessageNotReadableException e,
                                                                 HttpServletRequest request) {
        String message = ErrorConstants.UNREADABLE_BODY;
        if (e.getCause() instanceof JsonMappingException mapping && !mapping.getPath().isEmpty()) {
            message = mapping.getPath().get(0).getFieldName() + ": " + ErrorConstants.INVALID_VALUE;
        }
        return buildResponse(HttpStatus.BAD_REQUEST, message, request);
    }

    // Statusul din body si cel din raspunsul HTTP vin din acelasi HttpStatus.
    private ResponseEntity<ApiErrorResponse> buildResponse(HttpStatus status, String message,
                                                           HttpServletRequest request) {
        ApiErrorResponse body = ApiErrorResponse.of(status.value(), status.name(), message, request.getRequestURI());
        return ResponseEntity.status(status).body(body);
    }
}
