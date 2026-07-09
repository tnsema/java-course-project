package com.thosem.abiijava.repository.preference;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.preference.UserPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserPreferenceRepository extends JpaRepository<UserPreference, Long> {

    Optional<UserPreference> findByUser(User user);

    boolean existsByUser(User user);
}
