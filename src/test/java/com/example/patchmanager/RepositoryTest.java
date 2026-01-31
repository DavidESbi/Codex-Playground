package com.example.patchmanager;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.patchmanager.data.CommitEntry;
import com.example.patchmanager.data.CommitRepository;
import com.example.patchmanager.data.Patch;
import com.example.patchmanager.data.PatchRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
class RepositoryTest {
    @Autowired
    private PatchRepository patchRepository;

    @Autowired
    private CommitRepository commitRepository;

    @Test
    void savesPatchAndCommitWithTimestamps() {
        Patch patch = new Patch();
        patch.setName("6.1.0");
        Patch savedPatch = patchRepository.save(patch);

        CommitEntry commit = new CommitEntry();
        commit.setCommitNumber("555");
        commit.setAuthor("Alex");
        commit.setDescription("Repo test");
        commit.setPatch(savedPatch);
        CommitEntry savedCommit = commitRepository.save(commit);

        assertThat(savedPatch.getCreatedAt()).isNotNull();
        assertThat(savedCommit.getCreatedAt()).isNotNull();
        assertThat(savedCommit.getPatch().getId()).isEqualTo(savedPatch.getId());
    }
}
