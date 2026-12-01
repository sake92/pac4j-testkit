package org.pac4j.testkit;

/** Always-on assertions, independent of the JVM's -ea flag. */
final class Check {

    private Check() {}

    static void that(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /** 302 or 303: pac4j answers a POST with 303 when it uses modern HTTP codes. */
    static boolean isRedirect(HttpResponse resp) {
        return resp.statusCode() == 302 || resp.statusCode() == 303;
    }
}
