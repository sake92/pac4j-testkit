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
        Check.that(expectedId.equals(resp.body().strip()),
                what + ": the protected endpoint must respond with the authenticated profile id '" + expectedId
                        + "' (is the profile propagated to the application?), got body: '" + resp.body() + "'");
    }

    /** 302 or 303: pac4j answers a POST with 303 when it uses modern HTTP codes. */
    static boolean isRedirect(HttpResponse resp) {
        return resp.statusCode() == 302 || resp.statusCode() == 303;
    }
}
