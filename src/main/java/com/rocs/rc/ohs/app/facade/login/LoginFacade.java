package com.rocs.rc.ohs.app.facade.login;

import com.rocs.rc.ohs.app.model.login.Login;
import com.rocs.rc.ohs.app.model.personnel.Personnel;

/**
 * Defines the login operations of the system.
 */
public interface LoginFacade {

    /**
     * Authenticates a user using the given credentials.
     *
     * @param username The username of the user.
     * @param password The password of the user.
     * @return The {@link Login} account of the authenticated user.
     */
    Login login(String username, String password);

    /**
     * Resets the password of an account after
     * its details are verified.
     *
     * @param email The email address of the account owner.
     * @param username The username of the account.
     * @param newPassword The new password.
     * @return True if the password was updated, false otherwise.
     * @throws IllegalArgumentException If a required value is missing.
     */
    boolean forgotPassword(String email, String username,
                           String newPassword)
            throws IllegalArgumentException;

    /**
     * Finds the clinic staff of the account that logged in, so the staff
     * who logged in is the one who handles the consultation.
     *
     * @param username The username of the account that logged in.
     * @return The {@link Personnel} of the account.
     * @throws IllegalArgumentException If the username is missing or the
     *         account is not a personnel.
     */
    Personnel findStaffByUsername(String username)
            throws IllegalArgumentException;
}
