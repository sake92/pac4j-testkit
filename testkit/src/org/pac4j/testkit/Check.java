package org.pac4j.testkit;

/** Always-on assertions, independent of the JVM's -ea flag. */
final class Check {

    private Check() {}

    static void that(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /**
     * 200 and the body is exactly the expected profile id: the protected endpoint echoes
     * the profile the framework hands to application code.
     */
    static void profile(HttpResponse resp, String expectedId, String what) {
        Check.that(resp.statusCode() == 200, what + ": expected 200, got " + resp);
        var body = resp.body().strip();
        String problem;
        if (body.isEmpty()) {
            problem = "an empty body: the application sees no profile (is the pac4j profile propagated to the request?)";
        } else if (body.equals(TestConstants.USERNAME) || body.equals(TestConstants.ADMIN_USERNAME)
                || body.equals(TestConstants.API_KEY_PROFILE_ID)) {
            problem = "'" + body + "': another user's profile (state leaked between requests?)";
        } else {
            problem = "'" + body + "': the body must be exactly the profile id (see the mandated endpoints in the README)";
        }
        Check.that(expectedId.equals(body), what + ": /protected must respond with the authenticated profile id '"
                + expectedId + "', got " + problem
                + ". Response: " + resp);
    }

    /** 302 or 303: pac4j answers a POST with 303 when it uses modern HTTP codes. */
    static boolean isRedirect(HttpResponse resp) {
        return resp.statusCode() == 302 || resp.statusCode() == 303;
    }
}
