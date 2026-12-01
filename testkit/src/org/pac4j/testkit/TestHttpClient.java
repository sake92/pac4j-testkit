package org.pac4j.testkit;

import okhttp3.*;

import java.io.IOException;
import java.util.*;

/**
 * Package-private OkHttp 4 wrapper for HTTP-level test scenarios.
 * Creates a fresh client per scenario with in-memory cookie jar.
 */
class TestHttpClient {

    private final OkHttpClient noFollowClient;

    TestHttpClient() {
        this.noFollowClient = new OkHttpClient.Builder()
                .cookieJar(new InMemoryCookieJar())
                .followRedirects(false)
                .followSslRedirects(false)
                .build();
    }

    HttpResponse get(String url, Map<String, String> headers) throws IOException {
        var req = new Request.Builder().url(url);
        headers.forEach(req::addHeader);
        return call(noFollowClient, req.build());
    }

    HttpResponse post(String url, Map<String, String> formParams) throws IOException {
        var formBody = new FormBody.Builder();
        formParams.forEach(formBody::add);
        var req = new Request.Builder().url(url).post(formBody.build());
        return call(noFollowClient, req.build());
    }

    HttpResponse getFollowRedirects(String url, Map<String, String> headers) throws IOException {
        var followClient = noFollowClient.newBuilder().followRedirects(true).followSslRedirects(true).build();
        var req = new Request.Builder().url(url);
        headers.forEach(req::addHeader);
        return call(followClient, req.build());
    }

    HttpResponse post(String url, Map<String, String> headers, Map<String, String> formParams) throws IOException {
        var formBody = new FormBody.Builder();
        formParams.forEach(formBody::add);
        var reqBuilder = new Request.Builder().url(url).post(formBody.build());
        headers.forEach(reqBuilder::addHeader);
        return call(noFollowClient, reqBuilder.build());
    }

    HttpResponse postFollowRedirects(String url, Map<String, String> formParams) throws IOException {
        var followClient = noFollowClient.newBuilder().followRedirects(true).followSslRedirects(true).build();
        var formBody = new FormBody.Builder();
        formParams.forEach(formBody::add);
        var req = new Request.Builder().url(url).post(formBody.build());
        return call(followClient, req.build());
    }

    private HttpResponse call(OkHttpClient client, Request req) throws IOException {
        try (var resp = client.newCall(req).execute()) {
            var hdrs = new HashMap<String, String>();
            for (var name : resp.headers().names()) {
                hdrs.put(name, resp.headers().get(name));
            }
            var body = resp.body() != null ? resp.body().string() : "";
            return new HttpResponse(resp.code(), hdrs, body);
        }
    }

    /** Merges cookies by name/domain/path; a response setting one cookie must not drop the others. */
    private static class InMemoryCookieJar implements CookieJar {
        private final List<Cookie> store = new ArrayList<>();

        @Override
        public synchronized void saveFromResponse(HttpUrl url, List<Cookie> cookies) {
            var now = System.currentTimeMillis();
            for (var cookie : cookies) {
                store.removeIf(c -> c.name().equals(cookie.name())
                        && c.domain().equals(cookie.domain())
                        && c.path().equals(cookie.path()));
                if (cookie.expiresAt() > now) {
                    store.add(cookie);
                }
            }
        }

        @Override
        public synchronized List<Cookie> loadForRequest(HttpUrl url) {
            var now = System.currentTimeMillis();
            store.removeIf(c -> c.expiresAt() <= now);
            return store.stream().filter(c -> c.matches(url)).toList();
        }
    }
}
