package com.fris.begems.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    /** Can return more than one row: the same email may own a separate account in each organization. */
    List<User> findAllByEmailIgnoreCase(String email);

    boolean existsByOrganizationIdAndEmailIgnoreCase(UUID organizationId, String email);

    Optional<User> findByOrganizationIdAndEmailIgnoreCase(UUID organizationId, String email);

    List<User> findByOrganizationId(UUID organizationId);

    Optional<User> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
