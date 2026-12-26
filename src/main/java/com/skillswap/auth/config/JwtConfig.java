package com.skillswap.auth.config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import java.security.KeyStore;
import java.security.PrivateKey;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;

@Configuration
public class JwtConfig {
    public static final String ISSUER = "skillswap";
    public static final String AUDIENCE = "skillswap-api";

    // Development only. Restarting the app invalidates existing access tokens.
    @Bean
    @Profile("!prod")
    KeyPair signingKeys() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    @Bean
    @Profile("prod")
    KeyPair persistentKeys(@Value("${skillswap.signing-store}") Resource file,
                           @Value("${skillswap.signing-password}") char[] password,
                           @Value("${skillswap.signing-alias}") String alias) throws Exception {
        var store = KeyStore.getInstance("PKCS12");
        try (var input = file.getInputStream()) {
            store.load(input, password);
        }
        return new KeyPair(store.getCertificate(alias).getPublicKey(),
                (PrivateKey) store.getKey(alias, password));
    }

    @Bean
    JwtEncoder encoder(KeyPair keys) {
        var jwk = new RSAKey.Builder((RSAPublicKey) keys.getPublic())
                .privateKey(keys.getPrivate()).build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
    }

    @Bean
    JwtDecoder decoder(KeyPair keys, com.skillswap.user.repository.UserRepository users) {
        var decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) keys.getPublic()).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(ISSUER),
                new JwtTimestampValidator(Duration.ZERO),
                new JwtClaimValidator<java.util.List<String>>("aud",
                        values -> values != null && values.contains(AUDIENCE))));
        return token -> {
            Jwt jwt = decoder.decode(token);
            Number version = jwt.getClaim("login_version");
            if (version == null || !users.existsByIdAndLoginVersion(Long.parseLong(jwt.getSubject()), version.longValue())) {
                throw new BadJwtException("Session expired");
            }
            return jwt;
        };
    }

    // Map a JWT role such as USER to the authority Spring expects, ROLE_USER.
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        var roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");

        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }
}
