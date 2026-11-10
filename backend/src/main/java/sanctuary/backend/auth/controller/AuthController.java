package sanctuary.backend.auth.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import sanctuary.backend.auth.model.User;
import sanctuary.backend.auth.model.RefreshToken;
import sanctuary.backend.auth.model.Role;
import sanctuary.backend.auth.repository.RefreshTokenRepository;
import sanctuary.backend.auth.repository.UserRepository;
import sanctuary.backend.auth.security.JwtUtil;
import sanctuary.backend.auth.service.RefreshTokenService;
import sanctuary.backend.registry.application.AssignKeeper;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
class AuthController {

    @Autowired
    AuthenticationManager authenticationManager;
    @Autowired
    UserRepository userRepository;
    @Autowired
    RefreshTokenRepository refreshTokenRepository;
    @Autowired
    RefreshTokenService refreshTokenService;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    JwtUtil jwtUtils;
    @Autowired
    AssignKeeper assignKeeper;

    private final int accessExpSec;
    private final int refreshExpSec;

    public AuthController(@Value("${jwt.access_expiration}") int accessExpMs,
                          @Value("${jwt.refresh_expiration}") int refreshExpMs){
        this.accessExpSec = accessExpMs/1000;
        this.refreshExpSec = refreshExpMs/1000;
    }


    @PostMapping("/register")
    public ResponseEntity<String> registerUser(@RequestBody User user){
        if(userRepository.existsByUsername(user.getUsername())){
            return ResponseEntity.badRequest().body("User already taken");
        }
        User newUser = new User(
                null,
                user.getUsername(),
                encoder.encode(user.getPassword()),
                user.getRole() == null ? Role.SOIGNEUR : user.getRole());
        userRepository.save(newUser);
        if (newUser.getRole() == Role.SOIGNEUR) {
            assignKeeper.assignToAll(newUser.getUsername(), LocalDate.now());
        }
        return ResponseEntity.ok("User registered");
    }

    @PostMapping("/login")
    public ResponseEntity<Void> login(@RequestBody User user){
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        user.getUsername(),
                        user.getPassword()
                ));
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
                User authenticatedUser = userRepository.findByUsername(userDetails.getUsername());
                if (authenticatedUser.getRole() == Role.SOIGNEUR) {
                    assignKeeper.assignToAll(authenticatedUser.getUsername(), LocalDate.now());
                }
                refreshTokenRepository.findByUser(authenticatedUser)
                        .ifPresent(refreshTokenRepository::delete);
                RefreshToken refreshToken = refreshTokenService.createRefreshToken(authenticatedUser.getId());

        return ResponseEntity.ok()
                .header("Set-Cookie", accessCookie(jwtUtils.generateToken(userDetails.getUsername())).toString())
                .header("Set-Cookie", refreshCookie(refreshToken.getToken()).toString())
                .build();
    }

    @GetMapping("/me")
    public ResponseEntity<AuthenticatedUser> currentUser(Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName());
        return ResponseEntity.ok(new AuthenticatedUser(user.getUsername(), user.getRole()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@CookieValue(name = "refreshToken", required = false) String requestToken) {
        if (requestToken == null || requestToken.isBlank()) {
            return ResponseEntity.badRequest().body("Refresh token is required.");
        }
        return refreshTokenRepository.findByToken(requestToken)
                .map(token -> {
                    if (refreshTokenService.isTokenExpired(token)) {
                        refreshTokenRepository.delete(token);
                        return ResponseEntity.badRequest().body("Refresh token expired. Please login again.");
                    }
                    String newJwt = jwtUtils.generateToken(token.getUser().getUsername());
                    return ResponseEntity.ok()
                            .header("Set-Cookie", accessCookie(newJwt).toString())
                            .build();
                })
                .orElse(ResponseEntity.badRequest().body("Invalid refresh token."));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logoutUser(
            @CookieValue(name = "refreshToken", required = false) String requestToken) {

        if (requestToken != null && !requestToken.isBlank()) {
            refreshTokenRepository.findByToken(requestToken)
                    .ifPresent(refreshTokenRepository::delete);
        }
        return ResponseEntity.noContent()
                .header("Set-Cookie", expiredCookie("accessToken").toString())
                .header("Set-Cookie", expiredCookie("refreshToken").toString())
                .build();
    }

    @PatchMapping("/users/{username}/role")
    public ResponseEntity<String> changeRole(
            @PathVariable String username,
            @RequestBody RoleRequest request,
            Authentication authentication) {
        if (authentication.getName().equals(username)) {
            return ResponseEntity.badRequest().body("You cannot change your own role");
        }
        User user = userRepository.findByUsername(username);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        user.changeRole(request.role());
        userRepository.save(user);
        if (request.role() == Role.SOIGNEUR) {
            assignKeeper.assignToAll(user.getUsername(), LocalDate.now());
        }
        return ResponseEntity.ok("Role updated");
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserView>> users() {
        return ResponseEntity.ok(userRepository.findAll().stream()
                .map(user -> new UserView(user.getUsername(), user.getRole()))
                .toList());
    }

    private ResponseCookie accessCookie(String token) {
        return tokenCookie("accessToken", token, this.accessExpSec);
    }

    private ResponseCookie refreshCookie(String token) {
        return tokenCookie("refreshToken", token, this.refreshExpSec);
    }

    private ResponseCookie tokenCookie(String name, String value, long maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(false)
                .sameSite("Lax")
                .path("/api")
                .maxAge(maxAge)
                .build();
    }

    private ResponseCookie expiredCookie(String name) {
        return ResponseCookie.from(name, "")
                .httpOnly(true)
                .secure(false)
                .sameSite("Lax")
                .path("/api")
                .maxAge(0)
                .build();
    }

    record RoleRequest(Role role) {
    }

    record AuthenticatedUser(String username, Role role) {
    }

    record UserView(String username, Role role) {
    }

}
