package ru.ifmo.is.backend.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.Optional;

@ApplicationScoped
public class AccountRepository {
    @PersistenceContext(unitName = "moviePU")
    private EntityManager em;

    public record Credentials(String role, String salt, String hash) {}

    public boolean insertUser(String login, String salt, String hash) {
        return em.createNativeQuery("""
                INSERT INTO app_account (login, role, salt, hash)
                VALUES (?1, 'USER', ?2, ?3)
                ON CONFLICT (login) DO NOTHING
                """)
                .setParameter(1, login)
                .setParameter(2, salt)
                .setParameter(3, hash)
                .executeUpdate() == 1;
    }

    public Optional<Credentials> findCredentials(String login) {
        var rows = em.createNativeQuery("SELECT role, salt, hash FROM app_account WHERE login = ?1")
                .setParameter(1, login)
                .getResultList();
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        Object[] row = (Object[]) rows.get(0);
        return Optional.of(new Credentials((String) row[0], (String) row[1], (String) row[2]));
    }
}
