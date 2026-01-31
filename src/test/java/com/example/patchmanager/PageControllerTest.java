package com.example.patchmanager;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.patchmanager.data.CommitEntry;
import com.example.patchmanager.data.CommitRepository;
import com.example.patchmanager.data.Patch;
import com.example.patchmanager.data.PatchRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
    properties = {
        "spring.datasource.url=jdbc:h2:mem:patchmanager-pages;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
    }
)
@AutoConfigureMockMvc
class PageControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PatchRepository patchRepository;

    @Autowired
    private CommitRepository commitRepository;

    @Test
    void indexPageLoads() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Patch Manager")));
    }

    @Test
    void summaryPageRendersCommitLines() throws Exception {
        Patch patch = new Patch();
        patch.setName("5.0.0");
        patchRepository.save(patch);

        CommitEntry commit = new CommitEntry();
        commit.setCommitNumber("123");
        commit.setAuthor("Taylor");
        commit.setDescription("Summary output test");
        commit.setPatch(patch);
        commitRepository.save(commit);

        mockMvc.perform(get("/commits/summary"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("commit 123 Taylor")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Summary output test")));
    }

    @Test
    void docsRedirects() throws Exception {
        mockMvc.perform(get("/docs"))
            .andExpect(status().is3xxRedirection());
    }
}
