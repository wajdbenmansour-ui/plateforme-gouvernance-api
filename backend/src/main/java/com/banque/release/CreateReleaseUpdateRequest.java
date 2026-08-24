package com.banque.release;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class CreateReleaseUpdateRequest {

    @NotBlank
    private String release;

    @NotBlank
    private String description;

    @NotNull
    private LocalDate dateMiseEnProd;

    private String tachesChecklist;
}
