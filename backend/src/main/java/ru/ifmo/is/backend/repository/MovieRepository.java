package ru.ifmo.is.backend.repository;

import jakarta.data.page.Page;
import jakarta.data.page.PageRequest;
import jakarta.data.page.impl.PageRecord;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.*;

import ru.ifmo.is.backend.entity.Movie;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class MovieRepository {
    @PersistenceContext(unitName = "moviePU")
    private EntityManager em;

    private static final Map<String, String> STRING_COLUMNS = Map.of(
            "name", "m.name",
            "tagline", "m.tagline",
            "director", "d.name",
            "screenwriter", "s.name",
            "operator", "o.name"
    );

    private static String column(String field) {
        String column = STRING_COLUMNS.get(field);
        if (column == null) {
            throw new IllegalArgumentException("Неизвестное поле: " + field);
        }
        return column;
    }

    public Optional<Movie> findById(Long id) {
        return Optional.ofNullable(em.find(Movie.class, id));
    }

    public void useSerializableIsolation() {
        em.createNativeQuery("SET TRANSACTION ISOLATION LEVEL SERIALIZABLE").executeUpdate();
    }

    public record MovieTitle(Long id, String name, Long directorId, Long screenwriterId, String tagline) {}

    public List<MovieTitle> findTitles() {
        return em.createQuery("""
                SELECT m.id, m.name, d.id, s.id, m.tagline
                FROM Movie m LEFT JOIN m.director d LEFT JOIN m.screenwriter s
                """, Object[].class).getResultList().stream()
                .map(row -> new MovieTitle((Long) row[0], (String) row[1],
                        (Long) row[2], (Long) row[3], (String) row[4]))
                .toList();
    }

    public Page<Movie> findPage(PageRequest pageRequest,
                                String filterField,
                                String filterValue,
                                String sortField,
                                boolean descending) {
        boolean filtered = filterValue != null && !filterValue.isEmpty();
        boolean sorted = sortField != null && !sortField.isEmpty();

        String from = "FROM Movie m LEFT JOIN m.director d LEFT JOIN m.screenwriter s JOIN m.operator o";

        String where = filtered ? " WHERE LOWER(" + column(filterField) + ") LIKE :value" : "";
        String sort = sorted ? column(sortField) + (descending ? " DESC, " : " ASC, ") : "";
        String order = " ORDER BY " + sort + "m.id ASC";

        TypedQuery<Movie> query = em.createQuery("SELECT m " + from + where + order, Movie.class);
        TypedQuery<Long> count = em.createQuery("SELECT COUNT(m) " + from + where, Long.class);

        if (filtered) {
            String value = "%" + filterValue.toLowerCase() + "%";
            query.setParameter("value", value);
            count.setParameter("value", value);
        }

        long offset = Math.multiplyExact(pageRequest.page() - 1, pageRequest.size());

        List<Movie> movies = query
                .setFirstResult(Math.toIntExact(offset))
                .setMaxResults(pageRequest.size())
                .getResultList();

        return new PageRecord<>(pageRequest, movies, count.getSingleResult());
    }

    public Movie save(Movie movie) {
        Movie managed = em.merge(movie);
        em.flush();
        em.refresh(managed);
        return managed;
    }


    public void insertImported(Movie movie) {
        em.persist(movie);
        em.flush();
    }

    public void delete(Movie movie) {
        em.remove(movie);
    }

// Спецоперации

    public long getGoldenPalmSum() {
        return (Long) em
                .createNativeQuery("SELECT golden_palm_sum()")
                .getSingleResult();
    }

    public Movie findLatestMovie() {
        Movie movie;
        try {
            movie = (Movie) em
                    .createNativeQuery("SELECT * FROM latest_movie()",
                            Movie.class)
                    .getSingleResult();
        } catch (NoResultException e) {
            throw new EntityNotFoundException("Фильм не найден!");
        }
        return movie;
    }

    public List<Movie> findMoviesWithUsaBoxOfficeGreater(int value) {
        return em.createNativeQuery(
                        "SELECT * FROM movies_usa_box_office_greater(?1)",
                        Movie.class)
                .setParameter(1, value)
                .getResultList();
    }

    public int awardLongMovies(int minLength, int oscarsCount) {
        return (Integer) em.createNativeQuery(
                        "SELECT award_long_movies(?1, ?2)")
                .setParameter(1, minLength)
                .setParameter(2, oscarsCount)
                .getSingleResult();
    }
}
