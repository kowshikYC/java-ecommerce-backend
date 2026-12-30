package com.kowshik.store;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

@Embeddable
@JsonIgnoreProperties("id")
public record ProductDetails(
        @NotBlank @Size(max = 255)
        @Column(nullable = false)
        String title,

        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2)
        @Column(nullable = false, precision = 12, scale = 2)
        BigDecimal price,

        @NotBlank @Size(max = 4000)
        @Column(nullable = false, length = 4000)
        String description,

        @NotBlank @Size(max = 255)
        @Column(nullable = false)
        String category,

        @NotBlank @Size(max = 2048)
        @URL(regexp = "https?://[^/\\s]+(?:/\\S*)?", message = "must be an HTTP or HTTPS URL")
        @Column(nullable = false, length = 2048)
        String image,

        @NotNull @Valid @Embedded
        Rating rating) {

    @Embeddable
    public record Rating(
            @NotNull @PositiveOrZero @DecimalMax("5") @Digits(integer = 1, fraction = 2)
            @Column(name = "rating_rate", nullable = false, precision = 3, scale = 2)
            BigDecimal rate,

            @NotNull @PositiveOrZero
            @Column(name = "rating_count", nullable = false)
            Integer count) {
    }
}
