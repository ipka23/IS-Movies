package ru.ifmo.is.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import ru.ifmo.is.backend.entity.enums.Color;
import ru.ifmo.is.backend.entity.enums.Country;

@Entity
@Table(name = "person")
@Getter
@Setter
@NoArgsConstructor
public class Person {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "значение не может быть пустым")
    @Size(max = 255, message = "длина не должна превышать {max} символов")
    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "eye_color")
    private Color eyeColor;

    @NotNull(message = "обязательное поле")
    @Enumerated(EnumType.STRING)
    @Column(name = "hair_color", nullable = false)
    private Color hairColor;

    @Embedded
    @Valid
    private Location location;

    @Min(value = 1, message = "значение должно быть не меньше {value}")
    private Integer weight;

    @NotNull(message = "обязательное поле")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Country nationality;
}
