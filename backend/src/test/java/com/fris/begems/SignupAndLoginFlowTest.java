package com.fris.begems;

import static org.assertj.core.api.Assertions.assertThat;

import com.fris.begems.auth.dto.AuthResponse;
import com.fris.begems.auth.dto.LoginRequest;
import com.fris.begems.support.IntegrationTestSupport;
import com.fris.begems.user.dto.UserSummary;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class SignupAndLoginFlowTest extends IntegrationTestSupport {

    @Test
    void signupCreatesAnOrgAdminWhoCanThenLoginAndFetchTheirOwnProfile() {
        String email = uniqueEmail();
        AuthResponse signup = signup(email, "Gateway Mortgage Bank");
        assertThat(signup.accessToken()).isNotBlank();
        assertThat(signup.user().role().toString()).isEqualTo("ORG_ADMIN");
        assertThat(signup.user().organizationName()).isEqualTo("Gateway Mortgage Bank");

        ResponseEntity<AuthResponse> login = restTemplate.postForEntity(
                "/api/auth/login", new LoginRequest(email, "password123", null), AuthResponse.class);
        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(login.getBody().accessToken()).isNotBlank();

        ResponseEntity<UserSummary> me = restTemplate.exchange(
                "/api/users/me", HttpMethod.GET, authedRequest(login.getBody().accessToken()), UserSummary.class);
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(me.getBody().email()).isEqualTo(email);
    }

    @Test
    void sameEmailCanOwnASeparateAccountInASecondOrganization() {
        String email = uniqueEmail();
        AuthResponse firstOrg = signup(email, "First Org");

        ResponseEntity<AuthResponse> secondSignup = restTemplate.postForEntity(
                "/api/organizations/signup",
                new com.fris.begems.organization.dto.OrganizationSignupRequest(
                        "Second Org", "Bola", "Admin", email, "password123"),
                AuthResponse.class);
        assertThat(secondSignup.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(secondSignup.getBody().user().organizationName()).isEqualTo("Second Org");

        // Same email, same password, two different organizations: login can't resolve to one
        // account on its own, so it hands back the choices instead of a token.
        ResponseEntity<AuthResponse> ambiguousLogin = restTemplate.postForEntity(
                "/api/auth/login", new LoginRequest(email, "password123", null), AuthResponse.class);
        assertThat(ambiguousLogin.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ambiguousLogin.getBody().accessToken()).isNull();
        assertThat(ambiguousLogin.getBody().organizations()).hasSize(2);

        UUID firstOrgId = firstOrg.user().organizationId();
        ResponseEntity<AuthResponse> resolvedLogin = restTemplate.postForEntity(
                "/api/auth/login", new LoginRequest(email, "password123", firstOrgId), AuthResponse.class);
        assertThat(resolvedLogin.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resolvedLogin.getBody().accessToken()).isNotBlank();
        assertThat(resolvedLogin.getBody().user().organizationName()).isEqualTo("First Org");
    }

    @Test
    void wrongPasswordIsRejected() {
        String email = uniqueEmail();
        signup(email, "An Org");

        ResponseEntity<String> login = restTemplate.postForEntity(
                "/api/auth/login", new LoginRequest(email, "wrong-password", null), String.class);
        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
