package com.banque.api;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApiResourceDto {
    private String methodeHttp;
    private String chemin;
    private String politiqueThrottling;

    public static ApiResourceDto fromEntity(ApiResource r) {
        return ApiResourceDto.builder()
                .methodeHttp(r.getMethodeHttp())
                .chemin(r.getChemin())
                .politiqueThrottling(r.getPolitiqueThrottling())
                .build();
    }
}
