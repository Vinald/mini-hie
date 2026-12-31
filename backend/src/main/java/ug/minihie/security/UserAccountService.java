package ug.minihie.security;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import ug.minihie.audit.AuditLogService;
import ug.minihie.clinic.ClinicRepository;
import ug.minihie.common.NotFoundException;

import java.util.List;
import java.util.UUID;

// The ADMIN role's job: provisioning and deactivating staff accounts.
// Every change is written to the audit log, the same as patient access.
@Service
public class UserAccountService {

    private final UserRepository userRepository;
    private final ClinicRepository clinicRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;
    private final AuditLogService auditLogService;

    public UserAccountService(UserRepository userRepository, ClinicRepository clinicRepository,
                               PasswordEncoder passwordEncoder, CurrentUserProvider currentUserProvider,
                               AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.clinicRepository = clinicRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUserProvider = currentUserProvider;
        this.auditLogService = auditLogService;
    }

    public List<UserResponse> listAll() {
        return userRepository.findAllByOrderByUsernameAsc().stream().map(UserResponse::from).toList();
    }

    public UserResponse create(CreateUserRequest request) {
        // Same rule as V12's seeded accounts and Role's comment: a
        // clinician belongs to exactly one clinic, the oversight roles to
        // none.
        if (request.role() == Role.CLINICIAN) {
            if (request.clinicId() == null) {
                throw new IllegalArgumentException("a CLINICIAN account needs a clinicId");
            }
            if (!clinicRepository.existsById(request.clinicId())) {
                throw new NotFoundException("clinic not found: " + request.clinicId());
            }
        } else if (request.clinicId() != null) {
            throw new IllegalArgumentException(request.role() + " accounts are not tied to a clinic");
        }

        if (userRepository.existsByUsername(request.username())) {
            throw new IllegalStateException("username already taken: " + request.username());
        }

        User user = new User(UUID.randomUUID(), request.username(), passwordEncoder.encode(request.password()),
                request.role(), request.clinicId());
        user = userRepository.save(user);

        auditLogService.record("CREATE_USER", null, request.username() + " (" + request.role() + ")");
        return UserResponse.from(user);
    }

    public UserResponse setActive(UUID userId, boolean active) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("user not found: " + userId));

        // Stops an admin locking everyone out by deactivating themselves.
        if (!active && user.getUsername().equals(currentUserProvider.current().username())) {
            throw new IllegalArgumentException("you cannot deactivate your own account");
        }

        user.setActive(active);
        user = userRepository.save(user);

        auditLogService.record(active ? "ACTIVATE_USER" : "DEACTIVATE_USER", null, user.getUsername());
        return UserResponse.from(user);
    }
}
