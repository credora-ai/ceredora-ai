package io.credora.ai.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import java.io.IOException;
import java.time.Instant;
import java.util.Objects;

@Configuration
public class JwtConfig {

    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.public-key-location}")
            Resource publicKey,

            @Value("${credora.security.issuer}")
            String issuer,

            @Value("${spring.security.oauth2.resourceserver.jwt.audiences[0]}")
            String audience
    ) throws IOException {

        try (var inputStream = publicKey.getInputStream()) {

            var rsaPublicKey = RsaKeyConverters.x509()
                    .convert(inputStream);

            var decoder = NimbusJwtDecoder
                    .withPublicKey(rsaPublicKey)
                    .signatureAlgorithm(SignatureAlgorithm.RS256)
                    .build();

            decoder.setJwtValidator(
                    new DelegatingOAuth2TokenValidator<>(
                            JwtValidators.createDefaultWithIssuer(issuer),
                            new JwtAudienceValidator(audience),
                            new JwtClaimValidator<Instant>(
                                    "exp", Objects::nonNull
                            )
                    )
            );

            return decoder;
        }
    }
}