package ru.ifmo.is.backend.resource.json;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.type.LogicalType;
import jakarta.ws.rs.BadRequestException;
import ru.ifmo.is.backend.entity.Movie;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

public final class MovieImportJsonParser {
    private static final int MAX_MOVIES = 500;
    private static final ObjectReader READER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS, DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .withCoercionConfig(LogicalType.Textual, config -> config
                    .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                    .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                    .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail))
            .addModule(movieNumbers())
            .build().readerFor(Movie[].class);

    private MovieImportJsonParser() {
    }

    public static List<Movie> read(byte[] bytes) throws IOException {
        Movie[] movies;
        try {
            movies = READER.readValue(bytes);
        } catch (JsonMappingException error) {
            var path = error.getPath();
            if (path.isEmpty()) {
                throw new BadRequestException("Ожидается массив фильмов");
            }
            int row = path.get(0).getIndex() + 1;
            String field = String.join(".", path.stream().skip(1)
                    .map(JsonMappingException.Reference::getFieldName).filter(name -> name != null).toList());
            String detail = field.isEmpty() ? "ожидается объект фильма" : field + " — недопустимое значение";
            throw new BadRequestException("Запись " + row + ": " + detail);
        } catch (JsonProcessingException error) {
            throw new BadRequestException("Неверный JSON");
        }

        if (movies == null || movies.length == 0 || movies.length > MAX_MOVIES) {
            throw new BadRequestException("Ожидается массив от 1 до " + MAX_MOVIES + " фильмов");
        }
        for (int i = 0; i < movies.length; i++) {
            if (movies[i] == null) {
                throw new BadRequestException("Запись " + (i + 1) + ": ожидается объект фильма");
            }
        }
        return Arrays.asList(movies);
    }

    private static SimpleModule movieNumbers() {
        var integers = number(Integer.class, BigDecimal::intValueExact);
        var singlePrecision = number(Float.class, value -> {
            float result = value.floatValue();
            if (!Float.isFinite(result)) throw new ArithmeticException();
            return result;
        });
        return new SimpleModule()
                .addDeserializer(Integer.class, integers)
                .addDeserializer(int.class, integers)
                .addDeserializer(Long.class, number(Long.class, BigDecimal::longValueExact))
                .addDeserializer(float.class, singlePrecision)
                .addDeserializer(Double.class, number(Double.class, value -> {
                    double result = value.doubleValue();
                    if (!Double.isFinite(result)) throw new ArithmeticException();
                    return result;
                }));
    }

    private static <T> StdDeserializer<T> number(Class<T> type, Function<BigDecimal, T> convert) {
        return new StdDeserializer<>(type) {
            @Override
            public T deserialize(JsonParser parser, DeserializationContext context) throws IOException {
                if (!parser.currentToken().isNumeric()) {
                    return type.cast(context.handleUnexpectedToken(type, parser));
                }
                BigDecimal value = parser.getDecimalValue();
                try {
                    return convert.apply(value);
                } catch (ArithmeticException error) {
                    return context.reportInputMismatch(type, "Неверное целое число или значение вне диапазона");
                }
            }
        };
    }
}
