package ru.ifmo.is.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class Coordinates {

    @NotNull(message = "обязательное поле")
    @Min(value = -403, message = "значение должно быть не меньше {value}")
    @Column(name = "x", nullable = false)
    private Integer x;

    @NotNull(message = "обязательное поле")
    @Max(value = 851, message = "значение должно быть не больше {value}")
    @Column(name = "y", nullable = false)
    private Integer y;
}
