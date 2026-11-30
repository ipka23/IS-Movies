package ru.ifmo.is.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import ru.ifmo.is.backend.entity.enums.MovieGenre;
import ru.ifmo.is.backend.entity.enums.MpaaRating;

import java.util.Date;

@Entity
@Table(name = "movie")
@Getter
@Setter
@NoArgsConstructor
public class Movie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @NotBlank(message = "значение не может быть пустым")
    @Size(max = 255, message = "длина не должна превышать {max} символов")
    @Column(nullable = false)
    private String name;

    @NotNull(message = "обязательное поле")
    @Embedded
    @Valid
    private Coordinates coordinates;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "creation_date", nullable = false, updatable = false, insertable = false)
    private Date creationDate;

    @Min(value = 1, message = "значение должно быть не меньше {value}")
    @Column(name = "oscars_count", nullable = false)
    private int oscarsCount;

    @Min(value = 1, message = "значение должно быть не меньше {value}")
    @Column(nullable = false)
    private int budget;

    @Positive(message = "значение должно быть больше нуля")
    @Column(name = "total_box_office", nullable = false)
    private float totalBoxOffice;

    @Enumerated(EnumType.STRING)
    @Column(name = "mpaa_rating")
    private MpaaRating mpaaRating;

    @ManyToOne
    @JoinColumn(name = "director_id")
    private Person director;

    @ManyToOne
    @JoinColumn(name = "screenwriter_id")
    private Person screenwriter;

    @NotNull(message = "обязательное поле")
    @ManyToOne
    @JoinColumn(name = "operator_id", nullable = false)
    private Person operator;

    @Min(value = 1, message = "значение должно быть не меньше {value}")
    @Column(nullable = false)
    private int length;

    @Min(value = 1, message = "значение должно быть не меньше {value}")
    @Column(name = "golden_palm_count", nullable = false)
    private int goldenPalmCount;

    @Min(value = 1, message = "значение должно быть не меньше {value}")
    @Column(name = "usa_box_office", nullable = false)
    private int usaBoxOffice;

    @NotNull(message = "обязательное поле")
    @Size(max = 255, message = "длина не должна превышать {max} символов")
    @Column(nullable = false)
    private String tagline;

    @NotNull(message = "обязательное поле")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MovieGenre genre;

}
