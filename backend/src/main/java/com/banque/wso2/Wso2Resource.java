package com.banque.wso2;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Une "resource"/opération WSO2 : verbe HTTP + chemin + policy de
 * throttling associée. Correspond à un élément du tableau "operations"
 * renvoyé par GET /api/am/publisher/v4/apis/{id}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Wso2Resource {
    private String methodeHttp;
    private String chemin;
    private String politiqueThrottling;
}
