package ro.mycode.solarsyncbroker.system.security;

import jakarta.validation.constraints.NotBlank;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@NotBlank

public class SecurityConstants {
    public static final String TOKEN_PREFIX = "Bearer";
    public static final String JWT_TOKEN_HEADER = "Jwt-Token";
    public static final String AUTHORITIES = "authorities";
    public static final String ISSUER = "solar-sync-broker-api";
    public static final String AUDIENCE = "solar-sync-broker-clients";
    public static final String[] PUBLIC_URLS = {
            "/api/v1/auth/login",
            "/api/v1/auth/register"
    };


}
