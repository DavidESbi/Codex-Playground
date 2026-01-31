package com.example.patchmanager.api;

import com.example.patchmanager.data.CommitEntry;
import com.example.patchmanager.data.CommitRepository;
import com.example.patchmanager.data.Patch;
import com.example.patchmanager.data.PatchRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PatchManagerApiController {
    private final PatchRepository patchRepository;
    private final CommitRepository commitRepository;

    public PatchManagerApiController(PatchRepository patchRepository, CommitRepository commitRepository) {
        this.patchRepository = patchRepository;
        this.commitRepository = commitRepository;
    }

    @GetMapping("/patches")
    public List<PatchResponse> listPatches() {
        return patchRepository.findAll().stream()
            .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
            .map(patch -> new PatchResponse(
                patch.getId(),
                patch.getName(),
                patch.getDescription(),
                patch.getCreatedAt()
            ))
            .toList();
    }

    @PostMapping("/patches")
    public ResponseEntity<?> createPatch(@RequestBody PatchRequest request) {
        String name = request.name() == null ? "" : request.name().trim();
        if (name.isEmpty()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Patch name is required."));
        }

        if (patchRepository.findByName(name).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("Patch name must be unique."));
        }

        Patch patch = new Patch();
        patch.setName(name);
        patch.setDescription(request.description());
        patchRepository.save(patch);

        return ResponseEntity.status(HttpStatus.CREATED).body(new StatusResponse("created"));
    }

    @GetMapping("/commits")
    public List<CommitResponse> listCommits() {
        return commitRepository.findAllByOrderByCreatedAtDesc().stream()
            .map(commit -> new CommitResponse(
                commit.getId(),
                commit.getCommitNumber(),
                commit.getAuthor(),
                commit.getDescription(),
                commit.getPatch() != null ? commit.getPatch().getId() : null,
                commit.getCreatedAt()
            ))
            .toList();
    }

    @PostMapping("/commits")
    public ResponseEntity<?> createCommit(@RequestBody CommitRequest request) {
        String commitNumber = request.commitNumber() == null ? "" : request.commitNumber().trim();
        String author = request.author() == null ? "" : request.author().trim();
        String description = request.description() == null ? "" : request.description().trim();
        if (commitNumber.isEmpty() || author.isEmpty() || description.isEmpty()) {
            return ResponseEntity.badRequest().body(
                new ErrorResponse("commitNumber, author, and description are required.")
            );
        }

        Patch patch = null;
        if (request.patchId() != null) {
            patch = patchRepository.findById(request.patchId()).orElse(null);
        } else if (request.patchName() != null && !request.patchName().trim().isEmpty()) {
            String patchName = request.patchName().trim();
            Optional<Patch> existing = patchRepository.findByName(patchName);
            patch = existing.orElseGet(() -> {
                Patch created = new Patch();
                created.setName(patchName);
                created.setDescription(null);
                return patchRepository.save(created);
            });
        }

        CommitEntry entry = new CommitEntry();
        entry.setCommitNumber(commitNumber);
        entry.setAuthor(author);
        entry.setDescription(description);
        entry.setPatch(patch);
        commitRepository.save(entry);

        return ResponseEntity.status(HttpStatus.CREATED).body(new StatusResponse("created"));
    }

    @PutMapping("/commits/{id}/move")
    public ResponseEntity<?> moveCommit(@PathVariable Long id, @RequestBody MoveCommitRequest request) {
        CommitEntry entry = commitRepository.findById(id).orElse(null);
        if (entry == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("Commit not found."));
        }

        Patch patch = null;
        if (request.patchId() != null) {
            patch = patchRepository.findById(request.patchId()).orElse(null);
        }
        entry.setPatch(patch);
        commitRepository.save(entry);
        return ResponseEntity.ok(new StatusResponse("moved"));
    }

    private record ErrorResponse(String error) {}

    private record StatusResponse(String status) {}
}
