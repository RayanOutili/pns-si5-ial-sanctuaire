package sanctuary.backend.auth.security;

import sanctuary.backend.auth.model.Role;

import java.util.List;

/**
 * Routes and roles used by the HTTP security policy.
 */
public enum SecurityRoute {
    PUBLIC(
            List.of(
                    "/api/auth/register",
                    "/api/auth/login",
                    "/api/auth/refresh",
                    "/api/auth/logout",
                    "/api/sante",
                    "/api/test/all"
            )
    ),
    REGISTRY(
            List.of(Role.DIRECTION, Role.VETERINAIRE, Role.SOIGNEUR),
            "/api/registre/**"
    ),
    SOINS(
            List.of(Role.SOIGNEUR),
            "/api/soins/**"
    ),
    MEDICAL(
            List.of(Role.VETERINAIRE),
            "/api/dossier-medical/**"
    ),
    PROFILES(
            List.of(Role.VETERINAIRE, Role.SOIGNEUR),
            "/api/surveillance/profils/**"
    ),
    AUTH_USERS(
            List.of(Role.DIRECTION),
            "/api/auth/users/**"
    );

    private final List<String> patterns;
    private final List<Role> roles;

    SecurityRoute(List<String> patterns) {
        this.patterns = patterns;
        this.roles = List.of();
    }

    SecurityRoute(List<Role> roles, String... patterns) {
        this.patterns = List.of(patterns);
        this.roles = roles;
    }

    public List<String> patterns() {
        return patterns;
    }

    public boolean isPublic() {
        return roles.isEmpty();
    }

    public List<Role> roles() {
        return roles;
    }
}
