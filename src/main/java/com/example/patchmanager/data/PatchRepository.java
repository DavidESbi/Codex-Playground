package com.example.patchmanager.data;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatchRepository extends JpaRepository<Patch, Long> {
    Optional<Patch> findByName(String name);
}
