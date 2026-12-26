package com.skillswap.common;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info=@Info(title="SkillSwap API",version="1.0",
        description="Register and log in under /api/auth. Authorize with the returned access token."),
        security=@SecurityRequirement(name="bearer"))
@SecurityScheme(name="bearer", type=SecuritySchemeType.HTTP, scheme="bearer", bearerFormat="JWT")
public class ApiDocumentation {}
