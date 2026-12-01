package org.pac4j.testkit;

import org.pac4j.core.context.CallContext;
import org.pac4j.core.credentials.Credentials;
import org.pac4j.core.credentials.TokenCredentials;
import org.pac4j.core.credentials.UsernamePasswordCredentials;
import org.pac4j.core.credentials.authenticator.Authenticator;
import org.pac4j.core.profile.CommonProfile;

import java.util.Objects;
import java.util.Optional;

/**
 * Authenticators that accept exactly the credentials in {@link TestConstants}.
 * Used by {@link TestConfigs}; also usable when an integrator builds its own {@code Config}.
 */
public final class TestAuthenticators {

    private TestAuthenticators() {}

    /**
     * Accepts {@code USERNAME/PASSWORD} (gets {@code ROLE_USER})
     * and {@code ADMIN_USERNAME/ADMIN_PASSWORD} (gets {@code ROLE_ADMIN}).
     */
    public static Authenticator usernamePassword() {
        return (CallContext ctx, Credentials credentials) -> {
            if (!(credentials instanceof UsernamePasswordCredentials creds)) {
                return Optional.empty();
            }
            String role;
            if (TestConstants.USERNAME.equals(creds.getUsername()) && TestConstants.PASSWORD.equals(creds.getPassword())) {
                role = TestConstants.ROLE_USER;
            } else if (TestConstants.ADMIN_USERNAME.equals(creds.getUsername()) && TestConstants.ADMIN_PASSWORD.equals(creds.getPassword())) {
                role = TestConstants.ROLE_ADMIN;
            } else {
                return Optional.empty();
            }
            var profile = new CommonProfile();
            profile.setId(creds.getUsername());
            profile.addRole(role);
            creds.setUserProfile(profile);
            return Optional.of(creds);
        };
    }

    /** Accepts only {@code API_KEY}; the profile gets {@code ROLE_USER}. */
    public static Authenticator apiKey() {
        return (CallContext ctx, Credentials credentials) -> {
            if (!(credentials instanceof TokenCredentials creds) || !Objects.equals(TestConstants.API_KEY, creds.getToken())) {
                return Optional.empty();
            }
            var profile = new CommonProfile();
            profile.setId(TestConstants.API_KEY_PROFILE_ID);
            profile.addRole(TestConstants.ROLE_USER);
            creds.setUserProfile(profile);
            return Optional.of(creds);
        };
    }
}
