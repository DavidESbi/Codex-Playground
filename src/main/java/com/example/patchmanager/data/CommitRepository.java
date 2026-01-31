package com.example.patchmanager.data;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommitRepository extends JpaRepository<CommitEntry, Long> {
    List<CommitEntry> findAllByOrderByCreatedAtDesc();
}
