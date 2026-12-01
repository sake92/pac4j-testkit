package org.pac4j.testkit;

import java.util.List;
import java.util.Map;

/**
 * Package-private: returned by {@link TestHttpClient} methods, consumed by scenario checks.
 * {@code headers} is case-insensitive and keeps the last value per name;
 * {@code setCookies} keeps every raw {@code Set-Cookie} value.
 */
record HttpResponse(int statusCode, Map<String, String> headers, List<String> setCookies, String body) {
    @Override
    public String toString() {
        return statusCode + " " + body;
    }
}
