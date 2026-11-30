package ru.ifmo.is.backend.resource;

import jakarta.data.page.Page;
import jakarta.data.page.PageRequest;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import ru.ifmo.is.backend.websocket.MovieWebSocketServer;
import ru.ifmo.is.backend.entity.Movie;
import ru.ifmo.is.backend.service.MovieService;

@Path("/movies")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MovieResource {

    @Inject
    private MovieService service;

    @GET
    public Response getMovies(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("10") int size,
            @QueryParam("filterField") @DefaultValue("name") String filterField,
            @QueryParam("filter") @DefaultValue("") String filter,
            @QueryParam("sortBy") @DefaultValue("") String sortBy,
            @QueryParam("order") @DefaultValue("asc") String order) {

        if (page < 0 || size <= 0) {
            throw new BadRequestException("Номер страницы должен быть больше или равен 0, размер страницы должен быть больше 0!");
        }
        if (!order.equals("asc") && !order.equals("desc")) {
            throw new BadRequestException("Порядок должен быть по возрастанию или по убыванию!");
        }

        PageRequest pageRequest = PageRequest.ofPage(page + 1, size, true);

        try {
            Page<Movie> movies = service.getPage(
                    pageRequest, filterField, filter, sortBy, order.equals("desc")
            );

            return Response.ok(movies.content())
                    .header("X-Total-Count", movies.totalElements())
                    .build();
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }
    }

    @GET
    @Path("/{id}")
    public Movie getById(@PathParam("id") Long id) {
        Movie movie = service.getById(id);

        if (movie == null) {
            throw new NotFoundException("Фильм не найден!");
        }

        return movie;
    }

    @POST
    public Response create(@NotNull(message = "обязательное поле") @Valid Movie movie) {
        Movie created = service.create(movie);

        MovieWebSocketServer.broadcast("update");

        return Response.status(Response.Status.CREATED)
                .entity(created)
                .build();
    }

    @PUT
    @Path("/{id}")
    public Movie update(@PathParam("id") Long id,
                        @NotNull(message = "обязательное поле") @Valid Movie movie) {
        Movie updated = service.update(id, movie);

        if (updated == null) {
            throw new NotFoundException("Фильм не найден!");
        }

        MovieWebSocketServer.broadcast("update");
        return updated;
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id, @QueryParam("version") Long version) {
        if (!service.delete(id, version)) {
            throw new NotFoundException("Фильм не найден!");
        }

        MovieWebSocketServer.broadcast("update");
        return Response.noContent().build();
    }
}
