package ru.ifmo.is.backend.resource;

import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import ru.ifmo.is.backend.security.SessionAuthFilter;
import ru.ifmo.is.backend.service.AccountService;
import ru.ifmo.is.backend.service.AccountService.Identity;

import java.util.Map;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject
    private AccountService accounts;

    @Context
    private HttpServletRequest request;

    public record Credentials(String login, String password) {}

    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_JSON)
    public Identity login(Credentials credentials) {
        Identity identity = credentials == null
                ? null
                : accounts.login(credentials.login(), credentials.password());

        if (identity == null) {
            throw unauthorized("Неверный логин или пароль");
        }

        startSession(identity);
        return identity;
    }

    @POST
    @Path("/register")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response register(Credentials registration) {
        if (registration == null) {
            throw new BadRequestException("Введите логин и пароль");
        }
        var identity = accounts.register(registration.login(), registration.password());
        startSession(identity);
        return Response.status(Response.Status.CREATED).entity(identity).build();
    }

    private void startSession(Identity identity) {
        var oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }

        var session = request.getSession(true);
        session.setMaxInactiveInterval(1800);
        session.setAttribute(SessionAuthFilter.IDENTITY_ATTRIBUTE, identity);
    }

    @GET
    @Path("/me")
    public Identity me() {
        return requireIdentity(request);
    }

    @POST
    @Path("/logout")
    public Response logout() {
        var session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return Response.noContent().build();
    }

    static Identity requireIdentity(HttpServletRequest request) {
        Identity identity = SessionAuthFilter.identity(request.getSession(false));
        if (identity == null) {
            throw unauthorized("Войдите в систему");
        }
        return identity;
    }

    private static ClientErrorException unauthorized(String message) {
        return new ClientErrorException(
                Response.status(Response.Status.UNAUTHORIZED)
                        .type(MediaType.APPLICATION_JSON)
                        .entity(Map.of("message", message))
                        .build()
        );
    }
}
