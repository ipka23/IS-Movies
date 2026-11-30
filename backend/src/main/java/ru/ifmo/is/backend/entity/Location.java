package ru.ifmo.is.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class Location {

    @Column(name = "location_x")
    private Double x;

    @Column(name = "location_y", nullable = false)
    @NotNull(message = "обязательное поле")
    private Long y;

    @Size(min = 1, max = 255, message = "длина должна быть от {min} до {max} символов")
    @Column(name = "location_name")
    private String name;
}
