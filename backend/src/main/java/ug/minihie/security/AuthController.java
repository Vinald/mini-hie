package ug.minihie.security;

import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ug.minihie.common.InvalidCredentialsException;

@RestController
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        // Checked after the password so a wrong guess can't tell whether
        // an account exists but is deactivated. A token issued before
        // deactivation stays valid until it expires (app.jwt.expiration-ms),
        // since requests are authorized from the token alone.
        if (!user.isActive()) {
            throw new AccessDeniedException("account is deactivated");
        }

        String token = jwtService.generateToken(user);
        return new LoginResponse(token, user.getRole(), user.getClinicId());
    }
}
