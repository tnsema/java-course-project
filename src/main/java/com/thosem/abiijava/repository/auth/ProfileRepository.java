package com.thosem.abiijava.repository.auth;

import com.thosem.abiijava.entity.auth.Profile;
import com.thosem.abiijava.entity.auth.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProfileRepository extends JpaRepository<Profile, Long> {

    Optional<Profile> findByUser(User user);

    List<Profile> findByUserRolesNameOrderByCreatedAtDesc(String roleName);

    boolean existsByUser(User user);
}
