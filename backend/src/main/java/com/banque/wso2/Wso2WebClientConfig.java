package com.banque.wso2;

import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

@Configuration
public class Wso2WebClientConfig {

    @Value("${wso2.trust-all-certs:true}")
    private boolean trustAllCerts;

    @Bean
    public WebClient.Builder webClientBuilder() {

        if (!trustAllCerts) {
            return WebClient.builder();
        }

        try {

            SslContext sslContext = SslContextBuilder.forClient()
                    .trustManager(InsecureTrustManagerFactory.INSTANCE)
                    .build();

            HttpClient httpClient = HttpClient.create()
                    .secure(ssl -> ssl.sslContext(sslContext));

            return WebClient.builder()
                    .clientConnector(new ReactorClientHttpConnector(httpClient));

        } catch (Exception e) {
            throw new RuntimeException("Impossible de créer le contexte SSL", e);
        }
    }
}


