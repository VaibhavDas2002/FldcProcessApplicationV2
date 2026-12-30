package com.nic.fldcprocessapplicationv2.exception;

public class WorkflowPersistenceException extends RuntimeException {
    public WorkflowPersistenceException(String message) {
        super(message);
    }

    public WorkflowPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
