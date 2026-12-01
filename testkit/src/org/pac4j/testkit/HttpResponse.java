package org.pac4j.testkit;

import java.util.List;
import java.util.Map;

/**
 * Package-private: returned by {@link TestHttpClient} methods, consumed by scenario checks.
 * {@code request} is the request line that produced this response (the last one, after redirects);
 * {@code redirects} lists the earlier hops when redirects were followed.
 * {@code headers} is case-insensitive and keeps the last value per name;
 * {@code setCookies} keeps every raw {@code Set-Cookie} value.
 * {@code toString()} is what failure messages show, so it carries everything an integrator needs to debug.
 */
record HttpResponse(String request, int statusCode, Map<String, String> headers, List<String> setCookies,
                    String body, List<String> redirects) {

    private static final int MAX_BODY = 300;

    @Override
    public String toString() {
        var sb = new StringBuilder().append(statusCode);
        var hint = hint(statusCode);
        if (hint != null) {
            sb.append(" (").append(hint).append(')');
        }
        sb.append(" for ").append(request);
        if (!redirects.isEmpty()) {
            sb.append(", after redirects [").append(String.join(" -> ", redirects)).append(']');
        }
        var location = headers.get("Location");
        if (location != null) {
            sb.append(", Location: ").append(location);
        }
        var b = body.strip().replaceAll("\\s+", " ");
        if (!b.isEmpty()) {
            sb.append(", body: '").append(b.length() > MAX_BODY ? b.substring(0, MAX_BODY) + "..." : b).append('\'');
        }
        return sb.toString();
    }

    private static String hint(int status) {
        return switch (status) {
            case 404 -> "endpoint not mapped? see the mandated endpoints in the README";
            case 405 -> "method not allowed: is the endpoint mapped for this HTTP method?";
            case 401 -> "not authenticated";
            case 403 -> "authenticated but not authorized";
            default -> status >= 500 ? "server error: check the server log" : null;
        };
    }
}