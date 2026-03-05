package co.masterbranch.common.config.exceptions;

import org.springframework.http.HttpStatus;

public class AppBaseException extends RuntimeException {
    private final HttpStatus status;

    private String logMessage;

    private String params;

    public AppBaseException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public AppBaseException(String message, HttpStatus status, String logMessage) {
        super(message);
        this.status = status;
        this.logMessage = logMessage;
    }

    public AppBaseException(String message, HttpStatus status, String logMessage, String params) {
        super(message);
        this.status = status;
        this.logMessage = logMessage;

        this.params = params;
    }

    public AppBaseException(String message, String params, HttpStatus status) {
        super(message);
        this.status = status;
        this.params = params;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getLogMessage() {
        return logMessage;
    }

    public String getParams() {
        return params;
    }

    public void setParams(String params) {
        this.params = params;
    }

    @Override
    public void printStackTrace() {

    }
}
