package com.showstopper.api.core.exception;

/**
 * Fallo al contactar un servicio externo (p. ej. Riot API).
 */
public class ExternalServiceException extends RuntimeException {

    private final String serviceName;

    public ExternalServiceException(String message) {
        this(message, null);
    }

    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
        this.serviceName = "Riot";
    }

    public String getServiceName() {
        return serviceName;
    }
}
