package com.vishal.library.web;

import com.vishal.library.model.Member;
import com.vishal.library.service.LibraryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/members")
public class MemberController {

    private final LibraryService library;

    public MemberController(LibraryService library) {
        this.library = library;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("members", library.allMembers());
        return "members/list";
    }

    @GetMapping("/new")
    public String form() {
        return "members/form";
    }

    @PostMapping
    public String create(@RequestParam String name,
                         @RequestParam String email,
                         @RequestParam(required = false) String phone,
                         RedirectAttributes redirect) {
        try {
            Member saved = library.addMember(name, email, phone);
            redirect.addFlashAttribute("message", saved.getName() + " joined the library.");
            return "redirect:/members/" + saved.getId();
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/members/new";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Member member = library.getMember(id);
        model.addAttribute("member", member);
        model.addAttribute("loans", library.loansForMember(id));
        model.addAttribute("activeCount", library.activeLoanCountForMember(id));
        return "members/detail";
    }
}
