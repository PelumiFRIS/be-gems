package com.fris.begems.auth;

import com.fris.begems.audit.AuditAction;
import com.fris.begems.audit.AuditEntityType;
import com.fris.begems.audit.AuditLogService;
import com.fris.begems.auth.dto.AuthResponse;
import com.fris.begems.auth.dto.AuthResponse.OrganizationChoice;
import com.fris.begems.auth.dto.LoginRequest;
import com.fris.begems.common.ApiException;
import com.fris.begems.organization.OrganizationRepository;
import com.fris.begems.security.AppUserPrincipal;
import com.fris.begems.security.JwtService;
import com.fris.begems.user.User;
import com.fris.begems.user.UserRepository;
import com.fris.begems.user.UserStatus;
import com.fris.begems.user.dto.UserSummary;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final AuditLogService auditLogService;

    public AuthController(PasswordEncoder passwordEncoder, JwtService jwtService,
            UserRepository userRepository, OrganizationRepository organizationRepository,
            AuditLogService auditLogService) {
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.auditLogService = auditLogService;
    }

    /**
     * The same email can own a separate account in more than one organization, so a plain
     * email+password pair can match several rows. If it matches exactly one, we sign straight
     * in; if it matches more than one, we ask the client to resubmit with {@code organizationId}
     * set to one of the {@link OrganizationChoice} ids we return.
     */
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        List<User> matches = userRepository.findAllByEmailIgnoreCase(request.email()).stream()
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .filter(user -> passwordEncoder.matches(request.password(), user.getPasswordHash()))
                .toList();

        if (matches.isEmpty()) {
            throw ApiException.unauthorized("Invalid email or password");
        }

        User user;
        if (matches.size() == 1) {
            user = matches.get(0);
        } else if (request.organizationId() != null) {
            user = matches.stream()
                    .filter(candidate -> candidate.getOrganizationId().equals(request.organizationId()))
                    .findFirst()
                    .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));
        } else {
            List<OrganizationChoice> choices = matches.stream()
                    .map(candidate -> new OrganizationChoice(candidate.getOrganizationId(),
                            organizationName(candidate.getOrganizationId())))
                    .toList();
            return AuthResponse.chooseOrganization(choices);
        }

        AppUserPrincipal principal = new AppUserPrincipal(user);
        String token = jwtService.issueToken(user.getId(), user.getOrganizationId(), user.getEmail(), user.getRole());
        auditLogService.record(principal, AuditAction.LOGIN, AuditEntityType.AUTH, null, "Signed in");

        return AuthResponse.signedIn(token, UserSummary.from(user, organizationName(user.getOrganizationId())));
    }

    private String organizationName(UUID organizationId) {
        return organizationRepository.findById(organizationId)
                .orElseThrow(() -> ApiException.notFound("Organization not found"))
                .getName();
    }
}
