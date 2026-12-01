package org.pac4j.testkit;

import okhttp3.*;

import java.io.IOException;
import java.util.*;

/**
 * Package-private OkHttp 4 wrapper for HTTP-level test scenarios.
 * Creates a fresh client per scenario with in-memory cookie jar.
 */
class TestHttpClient {

    private final InMemoryCookieJar jar;
    private final OkHttpClient noFollowClient;

    TestHttpClient() {
        this(new InMemoryCookieJar());
    }

    private TestHttpClient(InMemoryCookieJar jar) {
        this.jar = jar;
        this.noFollowClient = new OkHttpClient.Builder()
                .cookieJar(jar)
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

    /** A new client holding a copy of this client's current cookies (e.g. an attacker who obtained them). */
    TestHttpClient withCopiedCookies() {
        var copy = new InMemoryCookieJar();
        synchronized (jar) {
            copy.store.addAll(jar.store);
        }
        return new TestHttpClient(copy);
    }

    private HttpResponse call(OkHttpClient client, Request req) throws IOException {
        try (var resp = client.newCall(req).execute()) {
            var hdrs = new TreeMap<String, String>(String.CASE_INSENSITIVE_ORDER);
            for (var name : resp.headers().names()) {
                hdrs.put(name, resp.headers().get(name));
            }
            var body = resp.body() != null ? resp.body().string() : "";
            var redirects = new ArrayList<String>();
            for (var prior = resp.priorResponse(); prior != null; prior = prior.priorResponse()) {
                redirects.addFirst(requestLine(prior.request()) + " -> " + prior.code());
            }
            return new HttpResponse(requestLine(resp.request()), resp.code(), hdrs, resp.headers("Set-Cookie"), body, redirects);
        } catch (java.net.ConnectException e) {
            throw new IOException(requestLine(req) + " failed: " + e.getMessage()
                    + ". Is the server running, and is the serverUrl passed to the scenario correct?", e);
        } catch (java.net.ProtocolException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("Too many follow-up requests")) {
                throw new IOException(requestLine(req) + ": redirect loop (" + e.getMessage() + "). Typical causes:"
                        + " the callback endpoint is not mapped, or the session (cookie) is lost between requests,"
                        + " so pac4j restarts the login every time.", e);
            }
            throw e;
        } catch (java.net.SocketTimeoutException e) {
            throw new IOException(requestLine(req) + " timed out: the server did not answer (blocked or deadlocked handler?)", e);
        }
    }

    private static String requestLine(Request req) {
        return req.method() + " " + req.url();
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
