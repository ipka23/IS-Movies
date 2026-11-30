package ru.ifmo.is.backend.resource;

import jakarta.inject.Inject;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.constraints.Min;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

import ru.ifmo.is.backend.websocket.MovieWebSocketServer;
import ru.ifmo.is.backend.entity.Movie;
import ru.ifmo.is.backend.entity.Person;
import ru.ifmo.is.backend.service.MovieService;
import ru.ifmo.is.backend.service.PersonService;

import java.util.List;

@Path("/special")
@Produces(MediaType.APPLICATION_JSON)
public class SpecialResource {

    @Inject
    private MovieService movieService;

    @Inject
    private PersonService personService;

    @GET
    @Path("/golden-palm-sum")
    public long goldenPalmSum() {
        return movieService.getGoldenPalmSum();
    }

    @GET
    @Path("/latest-movie")
    public Movie latestMovie() {
        try {
            return movieService.getLatestMovie();
        } catch (EntityNotFoundException e) {
            throw new NotFoundException("Фильм не найден!");
        }
    }

    @GET
    @Path("/usa-box-office")
    public List<Movie> moviesWithUsaBoxOfficeGreater(
            @QueryParam("value") int value) {
        return movieService.getMoviesWithUsaBoxOfficeGreater(value);
    }

    @GET
    @Path("/screenwriters-without-oscars")
    public List<Person> screenwritersWithoutOscars() {
        return personService.getScreenwritersWithoutOscars();
    }

    @POST
    @Path("/award-long-movies")
    public int awardLongMovies(
            @QueryParam("minLength") @Min(value = 1, message = "значение должно быть не меньше {value}") int minLength,
            @QueryParam("oscarsCount") @Min(value = 1, message = "значение должно быть не меньше {value}") int oscarsCount) {
        int updated = movieService.awardLongMovies(minLength, oscarsCount);

        if (updated > 0) {
            MovieWebSocketServer.broadcast("update");
        }
        return updated;
    }
}