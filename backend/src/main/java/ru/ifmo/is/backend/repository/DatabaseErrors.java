package ru.ifmo.is.backend.repository;

import jakarta.persistence.OptimisticLockException;

import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.function.Predicate;

public final class DatabaseErrors {
    private DatabaseErrors() {
    }

    public static boolean isConflict(Throwable error) {
        return anyCause(error, cause ->
                cause instanceof OptimisticLockException
                        || cause instanceof org.eclipse.persistence.exceptions.OptimisticLockException)
                || hasSqlState(error, state -> switch (state) {
            case "40001", "40P01", "23503" -> true;
            default -> false;
        });
    }

    public static boolean hasSqlState(Throwable error, Predicate<String> matches) {
        return anyCause(error, cause -> cause instanceof SQLException sql
                && sql.getSQLState() != null && matches.test(sql.getSQLState()));
    }

    private static boolean anyCause(Throwable error, Predicate<Throwable> matches) {
        var pending = new ArrayDeque<Throwable>();
        var visited = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        pending.add(error);
        while (!pending.isEmpty()) {
            Throwable cause = pending.removeFirst();
            if (!visited.add(cause)) {
                continue;
            }
            if (matches.test(cause)) {
                return true;
            }
            if (cause instanceof SQLException sql && sql.getNextException() != null) {
                pending.add(sql.getNextException());
            }
            if (cause.getCause() != null) {
                pending.add(cause.getCause());
            }
            Collections.addAll(pending, cause.getSuppressed());
        }
        return false;
    }
}
