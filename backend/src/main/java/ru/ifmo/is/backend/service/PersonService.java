package ru.ifmo.is.backend.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import ru.ifmo.is.backend.entity.Person;
import ru.ifmo.is.backend.repository.PersonRepository;

import java.util.List;

@ApplicationScoped
public class PersonService {
    public enum DeleteResult {DELETED, NOT_FOUND, IN_USE}

    @Inject
    private PersonRepository repository;

    public List<Person> getAll() {
        return repository.findAll();
    }

    @Transactional
    public Person create(Person person) {
        person.setId(null);
        return repository.save(person);
    }

    @Transactional
    public DeleteResult delete(Long id) {
        Person person = repository.findById(id).orElse(null);
        if (person == null) {
            return DeleteResult.NOT_FOUND;
        }
        if (repository.isUsedInMovies(id)) {
            return DeleteResult.IN_USE;
        }
        repository.delete(person);
        return DeleteResult.DELETED;
    }

// Спецоперации

    public List<Person> getScreenwritersWithoutOscars() {
        return repository.findScreenwritersWithoutOscars();
    }
}
