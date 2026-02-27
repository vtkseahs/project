package org.lab.Repositories;

import org.lab.Models.Owner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OwnerRepo extends JpaRepository<Owner, Long> {
    Optional<Owner> findByUsername(String username);
}
