package co.masterbranch.common.config.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(value = HttpStatus.NOT_FOUND)
public class NotFoundException extends AppBaseException {
    public NotFoundException(String message) {
        super("Not Found: " + message, HttpStatus.NOT_FOUND);
    }
}
