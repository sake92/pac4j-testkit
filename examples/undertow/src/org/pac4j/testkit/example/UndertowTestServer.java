package org.pac4j.testkit.example;

import io.undertow.Undertow;
import io.undertow.server.HttpServerExchange;
import io.undertow.server.handlers.BlockingHandler;
import io.undertow.server.handlers.PathHandler;
import io.undertow.server.handlers.form.EagerFormParsingHandler;
import io.undertow.server.handlers.form.FormData;
import io.undertow.server.handlers.form.FormDataParser;
import io.undertow.server.handlers.form.FormEncodedDataDefinition;
import io.undertow.server.handlers.form.FormParserFactory;
import io.undertow.server.session.InMemorySessionManager;
import io.undertow.server.session.SessionAttachmentHandler;
import io.undertow.server.session.SessionCookieConfig;
import io.undertow.util.Headers;
import io.undertow.util.Methods;
import io.undertow.util.StatusCodes;
import java.net.InetSocketAddress;
import org.pac4j.core.adapter.FrameworkAdapter;
import org.pac4j.core.config.Config;
import org.pac4j.core.context.CallContext;
import org.pac4j.core.credentials.UsernamePasswordCredentials;
import org.pac4j.http.client.indirect.FormClient;
import org.pac4j.undertow.context.UndertowSessionStore;
import org.pac4j.undertow.context.UndertowWebContext;
import org.pac4j.undertow.handler.CallbackHandler;
import org.pac4j.undertow.handler.LogoutHandler;
import org.pac4j.undertow.handler.SecurityHandler;
import org.pac4j.undertow.profile.UndertowProfileManager;

public class UndertowTestServer implements AutoCloseable {

    private final Undertow server;
    private final int port;

    public UndertowTestServer(Config config) {
        FrameworkAdapter.INSTANCE.applyDefaultSettingsIfUndefined(config);
        config.setProfileManagerFactory(UndertowProfileManager::new);

        var securityHandler = SecurityHandler.build(
            exchange -> {
                exchange.setStatusCode(StatusCodes.OK);
                exchange.getResponseSender().send("OK");
            },
            config
        );

        var adminSecurityHandler = SecurityHandler.build(
            exchange -> {
                exchange.setStatusCode(StatusCodes.OK);
                exchange.getResponseSender().send("ADMIN OK");
            },
            config,
            null,
            "admin"
        );

        var callbackHandler = CallbackHandler.build(config, null);

        var logoutHandler = new LogoutHandler(config, "/");

        var pathHandler = new PathHandler();
        pathHandler.addExactPath("/login", createLoginHandler(config));
        pathHandler.addExactPath("/protected", securityHandler);
        pathHandler.addExactPath("/protected/admin", adminSecurityHandler);
        pathHandler.addExactPath("/callback", callbackHandler);
        pathHandler.addExactPath("/logout", logoutHandler);

        var sessionManager = new InMemorySessionManager("SessionManager");
        var sessionConfig = new SessionCookieConfig();
        var sessionHandler = new SessionAttachmentHandler(pathHandler, sessionManager, sessionConfig);

        server = Undertow.builder()
            .addHttpListener(0, "localhost")
            .setHandler(sessionHandler)
            .build();
        server.start();

        port = ((InetSocketAddress) server.getListenerInfo().get(0).getAddress()).getPort();
    }

    public String baseUrl() {
        return "http://localhost:" + port;
    }

    @Override
    public void close() {
        server.stop();
    }

    private static BlockingHandler createLoginHandler(Config config) {
        var factory = FormParserFactory.builder()
            .addParser(new FormEncodedDataDefinition())
            .build();
        var formHandler = new EagerFormParsingHandler(factory);
        formHandler.setNext((HttpServerExchange exchange) -> {
            if (exchange.getRequestMethod().equals(Methods.GET)) {
                exchange.setStatusCode(StatusCodes.OK);
                exchange.getResponseHeaders().put(Headers.CONTENT_TYPE, "text/html; charset=utf-8");
                exchange.getResponseSender().send(LOGIN_FORM_HTML);
            } else if (exchange.getRequestMethod().equals(Methods.POST)) {
                processLoginPost(exchange, config);
            } else {
                exchange.setStatusCode(StatusCodes.METHOD_NOT_ALLOWED);
            }
        });
        return new BlockingHandler(formHandler);
    }

    private static void processLoginPost(HttpServerExchange exchange, Config config) {
        var formData = exchange.getAttachment(FormDataParser.FORM_DATA);
        if (formData == null) {
            exchange.setStatusCode(StatusCodes.BAD_REQUEST);
            exchange.getResponseSender().send("Missing form data");
            return;
        }

        var username = getFormValue(formData, "username");
        var password = getFormValue(formData, "password");

        var formClientOpt = config.getClients().findClient("FormClient");
        if (formClientOpt.isEmpty()) {
            exchange.setStatusCode(StatusCodes.INTERNAL_SERVER_ERROR);
            exchange.getResponseSender().send("FormClient not configured");
            return;
        }
        var formClient = (FormClient) formClientOpt.get();

        var credentials = new UsernamePasswordCredentials(username, password);

        try {
            var context = new UndertowWebContext(exchange);
            var sessionStore = new UndertowSessionStore(exchange);
            var callContext = new CallContext(context, sessionStore);

            var authenticator = formClient.getAuthenticator();
            var validatedCreds = authenticator.validate(callContext, credentials);
            if (validatedCreds.isEmpty()) {
                redirectToLoginError(exchange);
                return;
            }
            var profile = validatedCreds.get().getUserProfile();

            if (profile != null) {
                var profileManager = config.getProfileManagerFactory().apply(context, sessionStore);
                profileManager.save(true, profile, false);

                exchange.setStatusCode(StatusCodes.FOUND);
                exchange.getResponseHeaders().put(Headers.LOCATION, "/protected");
                exchange.endExchange();
            } else {
                redirectToLoginError(exchange);
            }
        } catch (Exception e) {
            redirectToLoginError(exchange);
        }
    }

    private static void redirectToLoginError(HttpServerExchange exchange) {
        exchange.setStatusCode(StatusCodes.FOUND);
        exchange.getResponseHeaders().put(Headers.LOCATION, "/login?error");
        exchange.endExchange();
    }

    private static String getFormValue(FormData formData, String name) {
        var val = formData.getFirst(name);
        return val != null ? val.getValue() : "";
    }

    private static final String LOGIN_FORM_HTML = "<html><body>\n"
        + "<form action=\"/login\" method=\"post\">\n"
        + "<input type=\"text\" name=\"username\" value=\"\" />\n"
        + "<input type=\"password\" name=\"password\" value=\"\" />\n"
        + "<input type=\"submit\" name=\"submit\" value=\"Submit\" />\n"
        + "</form>\n"
        + "</body></html>";
}
