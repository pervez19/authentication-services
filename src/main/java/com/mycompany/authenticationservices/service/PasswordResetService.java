package com.mycompany.authenticationservices.service;

import com.mycompany.authenticationservices.security.AuthenticatedUser;

public interface PasswordResetService {
    /** Not signed in: emails a one-time link if the email belongs to an active user; answers the same either way. */
    void forgotPassword(String email);

    /** Not signed in: sets the new password if the emailed token is valid, then signs the user out everywhere. */
    void confirmForgotPassword(String token, String newPassword);

    /** Signed in: changes the password after checking the current one, then signs the user out everywhere. */
    void resetPassword(AuthenticatedUser user, String currentPassword, String newPassword);
}
