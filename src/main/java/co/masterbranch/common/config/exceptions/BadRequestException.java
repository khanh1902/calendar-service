package co.masterbranch.common.config.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(value = HttpStatus.BAD_REQUEST)
public class BadRequestException extends AppBaseException {
    public BadRequestException(String message) {
        super("Bad Request: " + message, HttpStatus.BAD_REQUEST);
    }
}
