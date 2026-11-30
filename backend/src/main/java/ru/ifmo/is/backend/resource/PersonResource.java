package ru.ifmo.is.backend.resource;

import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import ru.ifmo.is.backend.websocket.MovieWebSocketServer;
import ru.ifmo.is.backend.entity.Person;
import ru.ifmo.is.backend.service.PersonService;

import java.util.List;
import java.util.Map;

@Path("/persons")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PersonResource {

    @Inject
    private PersonService service;

    @GET
    public List<Person> getAll() {
        return service.getAll();
    }

    @POST
    public Response create(@NotNull(message = "обязательное поле") @Valid Person person) {
        Person created = service.create(person);
        MovieWebSocketServer.broadcast("update");

        return Response.status(Response.Status.CREATED)
                .entity(created)
                .build();
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        switch (service.delete(id)) {
            case NOT_FOUND -> throw new NotFoundException("Человек не найден!");
            case IN_USE -> {
                return Response.status(Response.Status.CONFLICT)
                        .entity(Map.of("message", "Человек не может быть удалён, потому что принимал участие в создании фильма!"))
                        .build();
            }
            default -> {
            }
        }

        MovieWebSocketServer.broadcast("update");
        return Response.noContent().build();
    }
}
