package ru.ifmo.is.backend.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Validator;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import ru.ifmo.is.backend.entity.Movie;
import ru.ifmo.is.backend.entity.Person;
import ru.ifmo.is.backend.entity.ImportOperation;
import ru.ifmo.is.backend.repository.ImportHistoryRepository;
import ru.ifmo.is.backend.repository.MovieRepository;
import ru.ifmo.is.backend.repository.PersonRepository;
import ru.ifmo.is.backend.service.AccountService.Identity;

import java.util.Arrays;
import java.util.List;

@ApplicationScoped
public class MovieImportService {
    @Inject
    private MovieService movieService;

    @Inject
    private MovieRepository movieRepository;

    @Inject
    private PersonRepository personRepository;

    @Inject
    private ImportHistoryRepository historyRepository;

    @Inject
    private Validator validator;

    @Transactional()
    public long start(String login) {
        return historyRepository.start(login);
    }

    @Transactional()
    public void markFailed(long id) {
        historyRepository.markFailed(id);
    }

    public List<ImportOperation> getHistory(Identity user) {
        return "ADMIN".equals(user.role()) ? historyRepository.findAll() : historyRepository.findByLogin(user.login());
    }

    @Transactional()
    public int importMovies(List<Movie> movies, long historyId) {
        movieRepository.useSerializableIsolation();
        for (int index = 0; index < movies.size(); index++) {
            int row = index + 1;
            Movie movie = movies.get(index);
            validate(movie, row, "");
            movie.setId(null);
            movie.setVersion(null);
            movie.setDirector(person(movie.getDirector(), row, "director."));
            movie.setScreenwriter(person(movie.getScreenwriter(), row, "screenwriter."));
            movie.setOperator(person(movie.getOperator(), row, "operator."));
            try {
                movieService.checkUniqueness(movie);
            } catch (ClientErrorException conflict) {
                throw new ClientErrorException("Запись " + row + ": " + conflict.getMessage(), 409);
            }
            movieRepository.insertImported(movie);
        }

        historyRepository.markSucceeded(historyId, movies.size());
        return movies.size();
    }

    private void validate(Object value, int row, String prefix) {
        var errors = validator.validate(value);
        if (!errors.isEmpty()) {
            var error = errors.iterator().next();
            throw new BadRequestException("Запись " + row + ": " + prefix + error.getPropertyPath()
                    + " " + error.getMessage());
        }
    }

    private Person person(Person input, int row, String prefix) {
        if (input == null) {
            return null;
        }
        validate(input, row, prefix);
        List<Object> inputFields = personFields(input);
        for (Person candidate : personRepository.findByName(input.getName())) {
            if (inputFields.equals(personFields(candidate))) {
                return candidate;
            }
        }

        input.setId(null);
        return personRepository.save(input);
    }

    private List<Object> personFields(Person person) {
        var location = person.getLocation();
        return Arrays.asList(person.getName(), person.getEyeColor(), person.getHairColor(),
                person.getWeight(), person.getNationality(),
                location == null ? null : location.getX(),
                location == null ? null : location.getY(),
                location == null ? null : location.getName());
    }
}
