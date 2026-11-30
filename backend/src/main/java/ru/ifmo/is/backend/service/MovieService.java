package ru.ifmo.is.backend.service;

import jakarta.data.page.Page;
import jakarta.data.page.PageRequest;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import ru.ifmo.is.backend.entity.Movie;
import ru.ifmo.is.backend.entity.Person;
import ru.ifmo.is.backend.repository.PersonRepository;
import ru.ifmo.is.backend.repository.MovieRepository;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

@ApplicationScoped
public class MovieService {

    @Inject
    private MovieRepository repository;

    @Inject
    private PersonRepository persons;

    public Movie getById(Long id) {
        return repository.findById(id).orElse(null);
    }

    public Page<Movie> getPage(PageRequest pageRequest,
                               String filterField,
                               String filterValue,
                               String sortField,
                               boolean descending) {
        return repository.findPage(pageRequest, filterField, filterValue, sortField, descending);
    }

    @Transactional
    public Movie create(Movie movie) {
        repository.useSerializableIsolation();
        movie.setId(null);
        movie.setVersion(null);
        return save(movie);
    }

    @Transactional
    public Movie update(Long id, Movie movie) {
        repository.useSerializableIsolation();
        Movie current = repository.findById(id).orElse(null);
        if (current == null) {
            return null;
        }
        checkVersion(current, movie.getVersion());
        movie.setId(id);
        movie.setVersion(current.getVersion());
        return save(movie);
    }


    @Transactional
    public boolean delete(Long id, Long version) {
        Movie current = repository.findById(id).orElse(null);
        if (current == null) {
            return false;
        }

        checkVersion(current, version);
        repository.delete(current);
        return true;
    }

    private Movie save(Movie movie) {
        movie.setDirector(resolve(movie.getDirector(), "режиссёр"));
        movie.setScreenwriter(resolve(movie.getScreenwriter(), "сценарист"));
        movie.setOperator(resolve(movie.getOperator(), "оператор"));
        checkUniqueness(movie);
        return repository.save(movie);
    }

    void checkUniqueness(Movie movie) {
        Long directorId = movie.getDirector() == null ? null : movie.getDirector().getId();
        Long screenwriterId = movie.getScreenwriter() == null ? null : movie.getScreenwriter().getId();
        String name = normalize(movie.getName());
        String tagline = normalize(movie.getTagline());

        for (var currentMovie : repository.findTitles()) {
            if (currentMovie.id().equals(movie.getId())) {
                continue;
            }
            boolean sameName = normalize(currentMovie.name()).equals(name);
            if (sameName && Objects.equals(currentMovie.directorId(), directorId)) {
                throw new ClientErrorException("Название уже занято для этого режиссёра", 409);
            }
            if (sameName && screenwriterId != null && screenwriterId.equals(currentMovie.screenwriterId())) {
                throw new ClientErrorException("Название уже занято для этого сценариста", 409);
            }
            if (normalize(currentMovie.tagline()).equals(tagline)) {
                throw new ClientErrorException("Слоган уже занят", 409);
            }
        }
    }

    private static String normalize(String value) {
        return value.replaceAll("(?U)\\s+", " ").strip().toLowerCase(Locale.ROOT);
    }

    private Person resolve(Person reference, String role) {
        if (reference == null) {
            return null;
        }
        return persons.findById(reference.getId())
                .orElseThrow(() -> new BadRequestException("Связанный человек не найден (" + role + ")"));
    }

    private void checkVersion(Movie current, Long version) {
        if (version != null && !version.equals(current.getVersion())) {
            throw new ClientErrorException("Фильм уже изменён. Откройте актуальную версию", 409);
        }
    }

// Спецоперации

    public long getGoldenPalmSum() {
        return repository.getGoldenPalmSum();
    }

    public Movie getLatestMovie() {
        return repository.findLatestMovie();
    }

    public List<Movie> getMoviesWithUsaBoxOfficeGreater(int value) {
        return repository.findMoviesWithUsaBoxOfficeGreater(value);
    }

    @Transactional
    public int awardLongMovies(int minLength, int oscarsCount) {
        return repository.awardLongMovies(minLength, oscarsCount);
    }
}
