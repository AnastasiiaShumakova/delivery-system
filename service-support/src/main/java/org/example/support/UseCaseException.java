package org.example.support;

public class UseCaseException extends RuntimeException {
    public enum Kind { INVALID, NOT_FOUND, CONFLICT, UNAUTHORIZED, UNAVAILABLE }
    private final Kind kind;

    public UseCaseException(Kind kind, String detail) {
        super(detail);
        this.kind = kind;
    }

    public Kind kind() { return kind; }
}
