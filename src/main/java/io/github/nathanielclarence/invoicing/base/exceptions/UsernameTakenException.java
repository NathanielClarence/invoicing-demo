package io.github.nathanielclarence.invoicing.base.exceptions;

public class UsernameTakenException extends ConflictException {

    public UsernameTakenException(String username) {
        super("Username '" + username + "' is already in use");
    }
}
