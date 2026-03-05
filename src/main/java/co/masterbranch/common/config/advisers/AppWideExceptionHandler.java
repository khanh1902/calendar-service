package co.masterbranch.common.config.advisers;

import co.masterbranch.common.config.exceptions.ValidateException;
import co.masterbranch.common.dto.StandardResponse;
import co.masterbranch.common.config.exceptions.AppBaseException;
import co.masterbranch.common.config.exceptions.ErrorResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.util.Date;
import java.util.List;

@Slf4j
@RestControllerAdvice
@CrossOrigin
public class AppWideExceptionHandler {
    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleException(Exception e) {
        //log.error("handleException", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(StandardResponse.create("500", "ServerError", e.getLocalizedMessage()));
    }

    @ExceptionHandler(ValidateException.class)
    public ResponseEntity<?> handleValidationException(ValidateException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(StandardResponse.create("400", "BadRequest", e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidationException(MethodArgumentNotValidException e) {
        List<String> _messages = e.getBindingResult().getFieldErrors().stream().map(DefaultMessageSourceResolvable::getDefaultMessage).toList();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(StandardResponse.create("400", "BadRequest", _messages));
    }

    @Value("${project.name}")
    private String PROJECT_NAME;

    @ExceptionHandler(AppBaseException.class)
    public ResponseEntity<ErrorResponseDTO> handleAppException(AppBaseException exception, WebRequest webRequest) {
        ErrorResponseDTO errorResponseDto = new ErrorResponseDTO(
                exception.getStatus(),
                String.format("%s %s", PROJECT_NAME, exception.getMessage()),
                new Date()
        );
        return new ResponseEntity<>(errorResponseDto, exception.getStatus());
    }
}