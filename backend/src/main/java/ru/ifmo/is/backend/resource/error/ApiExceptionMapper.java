package ru.ifmo.is.backend.resource.error;

import jakarta.persistence.PersistenceException;
import jakarta.transaction.RollbackException;
import jakarta.transaction.TransactionalException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.eclipse.persistence.exceptions.EclipseLinkException;
import ru.ifmo.is.backend.repository.DatabaseErrors;

import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@Provider
public class ApiExceptionMapper implements ExceptionMapper<WebApplicationException> {
    private static final Logger LOG = Logger.getLogger(ApiExceptionMapper.class.getName());

    @Override
    public Response toResponse(WebApplicationException error) {
        Response original = error.getResponse();
        if (original.hasEntity()) {
            return original;
        }
        String detail = error.getMessage();
        if (detail == null || !detail.matches("(?s).*\\p{IsCyrillic}.*")) {
            detail = switch (original.getStatus()) {
                case 400 -> "Некорректные данные запроса.";
                case 401 -> "Войдите в систему.";
                case 403 -> "Доступ запрещён.";
                case 404 -> "Запрошенный ресурс не найден.";
                case 405 -> "Для этого запроса выбран неподдерживаемый метод.";
                case 406 -> "Запрошенный формат ответа не поддерживается.";
                case 415 -> "Формат данных запроса не поддерживается.";
                default -> "Не удалось выполнить запрос (HTTP " + original.getStatus() + ").";
            };
        }
        return Response.fromResponse(original)
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of("message", detail))
                .build();
    }

    @Provider
    public static class PersistenceErrors extends DatabaseExceptionMapper<PersistenceException> {
    }

    @Provider
    public static class TransactionErrors extends DatabaseExceptionMapper<TransactionalException> {
    }

    @Provider
    public static class EclipseLinkErrors extends DatabaseExceptionMapper<EclipseLinkException> {
    }

    @Provider
    public static class CommitErrors extends DatabaseExceptionMapper<RollbackException> {
    }

    public abstract static class DatabaseExceptionMapper<T extends Exception> implements ExceptionMapper<T> {
        @Override
        public Response toResponse(T error) {
            return transactionError(error);
        }
    }

    private static Response transactionError(Exception error) {
        if (DatabaseErrors.isConflict(error)) {
            return message(Response.Status.CONFLICT, "Данные изменились одновременно с вашим запросом. Обновите страницу и повторите действие.");
        }
        LOG.log(Level.SEVERE, "Ошибка транзакции", error);
        if (DatabaseErrors.hasSqlState(error, state -> switch (state) {
            case "42P01", "42703", "42883", "3F000" -> true;
            default -> false;
        })) {
            return message(Response.Status.SERVICE_UNAVAILABLE,
                    "База данных не настроена для этой версии приложения. Нужно выполнить миграцию ЛР № 2 (sql/lab2.sql).");
        }
        if (DatabaseErrors.hasSqlState(error, state -> "42501".equals(state) || state.startsWith("28"))) {
            return message(Response.Status.SERVICE_UNAVAILABLE,
                    "У приложения нет доступа к базе данных. Нужно проверить настройки подключения и права доступа.");
        }
        if (DatabaseErrors.hasSqlState(error, state -> state.startsWith("08")
                || "57P01".equals(state) || "57P02".equals(state) || "57P03".equals(state))) {
            return message(Response.Status.SERVICE_UNAVAILABLE,
                    "Сервер не может подключиться к базе данных. Повторите попытку после восстановления подключения.");
        }
        return message(Response.Status.INTERNAL_SERVER_ERROR,
                "Сервер не смог обработать запрос. Повторите попытку. Если ошибка повторится, обратитесь к администратору.");
    }

    private static Response message(Response.Status status, String message) {
        return Response.status(status).type(MediaType.APPLICATION_JSON)
                .entity(Map.of("message", message))
                .build();
    }
}
