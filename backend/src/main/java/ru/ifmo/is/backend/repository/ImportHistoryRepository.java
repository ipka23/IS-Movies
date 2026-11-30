package ru.ifmo.is.backend.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ru.ifmo.is.backend.entity.ImportOperation;

import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class ImportHistoryRepository {
    @PersistenceContext(unitName = "moviePU")
    private EntityManager em;

    public long start(String login) {
        return ((Number) em.createNativeQuery("""
                INSERT INTO import_history (login, status) VALUES (?1, 'RUNNING') RETURNING id
                """).setParameter(1, login).getSingleResult()).longValue();
    }

    public void markFailed(long id) {
        em.createNativeQuery("""
                UPDATE import_history SET status = 'FAILED' WHERE id = ?1 AND status = 'RUNNING'
                """).setParameter(1, id).executeUpdate();
    }

    public void markSucceeded(long id, int added) {
        em.createNativeQuery("""
                UPDATE import_history SET status = 'SUCCESS', added = ?1 WHERE id = ?2
                """).setParameter(1, added).setParameter(2, id).executeUpdate();
    }

    public List<ImportOperation> findAll() {
        return results(em.createNativeQuery("SELECT id, login, status, added FROM import_history ORDER BY id DESC")
                .getResultList());
    }

    public List<ImportOperation> findByLogin(String login) {
        return results(em.createNativeQuery("""
                SELECT id, login, status, added FROM import_history WHERE login = ?1 ORDER BY id DESC
                """).setParameter(1, login).getResultList());
    }

    private static List<ImportOperation> results(List<?> rows) {
        List<ImportOperation> result = new ArrayList<>(rows.size());
        for (Object item : rows) {
            Object[] values = (Object[]) item;
            String status = (String) values[2];
            Integer added = "SUCCESS".equals(status) ? (Integer) values[3] : null;
            result.add(new ImportOperation(((Number) values[0]).longValue(), (String) values[1], status, added));
        }
        return result;
    }
}
