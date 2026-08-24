package com.banque.api;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RevueSecuriteRequest {

    @NotNull
    private boolean approuve;

    /** Obligatoire si approuve = false */
    private String motifRejet;
}
