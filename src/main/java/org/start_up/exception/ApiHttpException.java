package org.start_up.exception;

public class ApiHttpException extends RuntimeException{

    private final String serviceName;
    private  final int statusCode;

    public ApiHttpException(String serviceName, int statusCode) {

        super(serviceName + " returned HTTP " + statusCode);

        this.serviceName = serviceName;
        this.statusCode = statusCode;
    }

    public String getServiceName(){
        return serviceName;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
