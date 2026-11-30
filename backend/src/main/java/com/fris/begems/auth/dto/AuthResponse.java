package com.fris.begems.auth.dto;

import com.fris.begems.user.dto.UserSummary;
import java.util.List;
import java.util.UUID;

/**
 * {@code organizations} is non-null only when the email/password pair matched more than one
 * account (one per organization): the client must resubmit the login with one of these ids as
 * {@code organizationId}. In the normal case {@code accessToken} and {@code user} are set and
 * {@code organizations} is null.
 */
public record AuthResponse(String accessToken, UserSummary user, List<OrganizationChoice> organizations) {

    public static AuthResponse signedIn(String accessToken, UserSummary user) {
        return new AuthResponse(accessToken, user, null);
    }

    public static AuthResponse chooseOrganization(List<OrganizationChoice> organizations) {
        return new AuthResponse(null, null, organizations);
    }

    public record OrganizationChoice(UUID organizationId, String organizationName) {
    }
}
