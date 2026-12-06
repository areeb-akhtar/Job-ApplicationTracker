package com.jobtracker.error;

public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }

    public NotFoundException(String resource, Long id) {
        this(resource + " with id " + id + " not found");
    }
}
