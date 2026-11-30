package ru.ifmo.is.backend.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ru.ifmo.is.backend.entity.Person;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class PersonRepository {

    @PersistenceContext(unitName = "moviePU")
    private EntityManager em;

    public List<Person> findAll() {
        return em.createQuery("SELECT p FROM Person p ORDER BY p.id", Person.class)
                .getResultList();
    }

    public Optional<Person> findById(Long id) {
        return id == null ? Optional.empty() : Optional.ofNullable(em.find(Person.class, id));
    }

    public List<Person> findByName(String name) {
        return em.createQuery("SELECT p FROM Person p WHERE p.name = :name ORDER BY p.id", Person.class)
                .setParameter("name", name)
                .getResultList();
    }

    public Person save(Person person) {
        em.persist(person);
        return person;
    }

    public boolean isUsedInMovies(Long id) {
        return em.createQuery(
                "SELECT COUNT(m) FROM Movie m WHERE m.director.id = :id"
                        + " OR m.screenwriter.id = :id OR m.operator.id = :id",
                Long.class
        ).setParameter("id", id).getSingleResult() > 0;
    }

    public void delete(Person person) {
        em.remove(person);
    }

// Спецоперации

    public List<Person> findScreenwritersWithoutOscars() {
        return em.createNativeQuery(
                        "SELECT * FROM screenwriters_without_oscars()",
                        Person.class
                )
                .getResultList();
    }
}
