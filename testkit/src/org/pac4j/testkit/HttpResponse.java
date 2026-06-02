package org.pac4j.testkit;

import java.util.Map;

/** Package-private: returned by {@link TestHttpClient} methods, consumed by scenario assertions. */
record HttpResponse(int statusCode, Map<String, String> headers, String body) {
    @Override
    public String toString() {
        return statusCode + " " + body;
    }
}
