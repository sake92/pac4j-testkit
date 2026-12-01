package org.pac4j.testkit.example;

import io.undertow.server.HttpHandler;
import io.undertow.util.StatusCodes;
import org.pac4j.undertow.account.Pac4jAccount;

/**
 * Protected resource: responds with the id of the profile the framework hands to application code
 * (empty body if there is none). The testkit checks it to verify profile propagation.
 */
final class ProfileIdHandler {

    private ProfileIdHandler() {}

    static final HttpHandler INSTANCE = ex -> {
        var securityContext = ex.getSecurityContext();
        var account = securityContext == null ? null : securityContext.getAuthenticatedAccount();
        var id = account instanceof Pac4jAccount pac4jAccount ? pac4jAccount.getProfile().getId() : "";
        ex.setStatusCode(StatusCodes.OK);
        ex.getResponseSender().send(id);
    };
}