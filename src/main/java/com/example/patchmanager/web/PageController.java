package com.example.patchmanager.web;

import com.example.patchmanager.data.CommitRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {
    private final CommitRepository commitRepository;

    public PageController(CommitRepository commitRepository) {
        this.commitRepository = commitRepository;
    }

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/commits/summary")
    public String summary(Model model) {
        model.addAttribute("commits", commitRepository.findAllByOrderByCreatedAtDesc());
        return "summary";
    }

    @GetMapping("/health")
    public String health() {
        return "forward:/api/health";
    }

    @GetMapping("/docs")
    public String docs() {
        return "redirect:/static/README.html";
    }
}
