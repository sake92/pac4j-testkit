package org.pac4j.testkit;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.*;
import org.pac4j.jwt.profile.JwtGenerator;

import java.security.*;
import java.security.interfaces.RSAPrivateKey;
import java.util.*;

/** Creates valid, expired, and invalid JWT tokens using a hardcoded RSA key pair. */
public final class TestTokens {

    private static final KeyPair KEY_PAIR = generateKeyPair();

    /** The RSA key pair used by both TestTokens and TestConfigs.jwtConfig(). */
    public static KeyPair keyPair() {
        return KEY_PAIR;
    }

    /** JWT for user "testuser" with ROLE_USER, valid for 1 hour. */
    public static String validUserToken() {
        return createToken(TestConstants.USERNAME, List.of(TestConstants.ROLE_USER), 3600);
    }

    /** JWT for user "admin" with ROLE_ADMIN, valid for 1 hour. */
    public static String validAdminToken() {
        return createToken(TestConstants.ADMIN_USERNAME, List.of(TestConstants.ROLE_ADMIN), 3600);
    }

    /** JWT for user "dualuser" with both ROLE_USER and ROLE_ADMIN, valid for 1 hour. */
    public static String validDualRoleToken() {
        return createToken("dualuser", List.of(TestConstants.ROLE_USER, TestConstants.ROLE_ADMIN), 3600);
    }

    /** JWT that is structurally valid but already expired (exp = 1 hour ago). */
    public static String expiredToken() {
        return createToken(TestConstants.USERNAME, List.of(TestConstants.ROLE_USER), -3600);
    }

    /** Garbage string that fails JWT parsing. */
    public static String invalidToken() {
        return "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJnYXJiYWdlIn0.invalidsignature";
    }

    private static String createToken(String subject, List<String> roles, int expiryOffsetSeconds) {
        var now = new Date();
        var claims = new JWTClaimsSet.Builder()
                .subject(subject)
                .claim(JwtGenerator.INTERNAL_ROLES, roles) // pac4j JwtAuthenticator maps only this claim to roles
                .issueTime(now)
                .expirationTime(new Date(now.getTime() + expiryOffsetSeconds * 1000L))
                .build();
        var header = new JWSHeader.Builder(JWSAlgorithm.RS256).build();
        var jwt = new SignedJWT(header, claims);
        try {
            jwt.sign(new RSASSASigner((RSAPrivateKey) KEY_PAIR.getPrivate()));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new RuntimeException("Failed to sign JWT", e);
        }
    }

    private static KeyPair generateKeyPair() {
        try {
            var gen = KeyPairGenerator.getInstance("RSA");
            gen.initialize(2048);
            return gen.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Failed to generate RSA key pair", e);
        }
    }

    private TestTokens() {}
}
