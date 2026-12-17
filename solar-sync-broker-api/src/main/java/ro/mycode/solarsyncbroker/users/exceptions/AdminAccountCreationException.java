package ro.mycode.solarsyncbroker.users.exceptions;

import ro.mycode.solarsyncbroker.system.constants.ErrorConstants;

public class AdminAccountCreationException extends RuntimeException {
    public AdminAccountCreationException() {
        super(ErrorConstants.CANNOT_CREATE_ADMIN);
    }
}
