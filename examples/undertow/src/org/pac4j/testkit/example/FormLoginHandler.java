package org.pac4j.testkit.example;

import io.undertow.server.HttpServerExchange;
import io.undertow.server.handlers.BlockingHandler;
import io.undertow.server.handlers.form.EagerFormParsingHandler;
import io.undertow.server.handlers.form.FormData;
import io.undertow.server.handlers.form.FormDataParser;
import io.undertow.server.handlers.form.FormEncodedDataDefinition;
import io.undertow.server.handlers.form.FormParserFactory;
import io.undertow.util.Headers;
import io.undertow.util.Methods;
import io.undertow.util.StatusCodes;
import org.pac4j.core.config.Config;
import org.pac4j.core.context.CallContext;
import org.pac4j.core.credentials.UsernamePasswordCredentials;
import org.pac4j.core.engine.savedrequest.DefaultSavedRequestHandler;
import org.pac4j.http.client.indirect.FormClient;
import org.pac4j.undertow.context.UndertowSessionStore;
import org.pac4j.undertow.context.UndertowWebContext;
import org.pac4j.undertow.http.UndertowHttpActionAdapter;

/** Creates the Undertow form login handler (GET returns HTML form, POST validates credentials). */
final class FormLoginHandler {

    private FormLoginHandler() {}

    static BlockingHandler create(Config config) {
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
                // new session id on login: a pre-login session id (possibly planted) must not become authenticated
                sessionStore.renewSession(context);
                var profileManager = config.getProfileManagerFactory().apply(context, sessionStore);
                profileManager.save(true, profile, false);

                // back to the URL saved when security redirected here; /protected if none
                var action = new DefaultSavedRequestHandler().restore(callContext, "/protected");
                UndertowHttpActionAdapter.INSTANCE.adapt(action, context);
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
