package ru.ifmo.is.backend.resource;

import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import ru.ifmo.is.backend.websocket.MovieWebSocketServer;
import ru.ifmo.is.backend.entity.ImportOperation;
import ru.ifmo.is.backend.repository.DatabaseErrors;
import ru.ifmo.is.backend.resource.json.MovieImportJsonParser;
import ru.ifmo.is.backend.service.MovieImportService;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@Path("/imports")
@Produces(MediaType.APPLICATION_JSON)
public class ImportResource {

    private static final int MAX_BYTES = 2_000_000;
    private static final Logger LOG =
            Logger.getLogger(ImportResource.class.getName());

    @Inject
    private MovieImportService importService;

    @Context
    private HttpServletRequest request;

    @GET
    public List<ImportOperation> getHistory() {
        return importService.getHistory(AuthResource.requireIdentity(request));
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response upload(InputStream body) {
        long historyId = importService.start(AuthResource.requireIdentity(request).login());

        int added;
        try {
            byte[] bytes = body.readNBytes(MAX_BYTES + 1);
            if (bytes.length > MAX_BYTES) {
                throw new ClientErrorException("Файл слишком большой", 413);
            }

            added = importService.importMovies(MovieImportJsonParser.read(bytes), historyId);
        } catch (Exception e) {
            importService.markFailed(historyId);

            if (DatabaseErrors.isConflict(e)) {
                return error(409, historyId,
                        "Конкурентное изменение; повторите импорт");
            }
            if (e instanceof WebApplicationException webException) {
                String message = webException.getMessage();
                return error(
                        webException.getResponse().getStatus(),
                        historyId,
                        message == null ? "Импорт отклонён" : message
                );
            }
            LOG.log(Level.WARNING, "Ошибка импорта " + historyId, e);
            return error(500, historyId, "Импорт отменён");
        }

        MovieWebSocketServer.broadcast("update");

        return Response.status(Response.Status.CREATED)
                .entity(Map.of("id", historyId, "added", added))
                .build();
    }

    private static Response error(int status, long id, String message) {
        return Response.status(status)
                .entity(Map.of("id", id, "message", message))
                .build();
    }
}
