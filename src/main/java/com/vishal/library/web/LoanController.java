package com.vishal.library.web;

import com.vishal.library.model.Loan;
import com.vishal.library.service.LibraryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class LoanController {

    private final LibraryService library;

    public LoanController(LibraryService library) {
        this.library = library;
    }

    @GetMapping("/loans")
    public String active(Model model) {
        model.addAttribute("loans", library.activeLoans());
        model.addAttribute("finePerDay", library.getFinePerDay());
        return "loans/list";
    }

    @GetMapping("/history")
    public String history(@RequestParam(required = false) Long memberId, Model model) {
        model.addAttribute("loans", memberId == null ? library.allLoans() : library.loansForMember(memberId));
        model.addAttribute("members", library.allMembers());
        model.addAttribute("selectedMember", memberId);
        model.addAttribute("finePerDay", library.getFinePerDay());
        return "loans/history";
    }

    @GetMapping("/overdue")
    public String overdue(Model model) {
        model.addAttribute("loans", library.overdueLoans());
        model.addAttribute("finePerDay", library.getFinePerDay());
        return "loans/overdue";
    }

    @PostMapping("/loans/{id}/return")
    public String returnCopy(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            Loan loan = library.returnLoan(id);
            String fine = loan.getFineAmount() > 0
                    ? " Fine due: Rs " + loan.getFineAmount() + "."
                    : " Returned on time, no fine.";
            redirect.addFlashAttribute("message", "\"" + loan.getBook().getTitle()
                    + "\" returned by " + loan.getMember().getName() + "." + fine);
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/loans";
    }
}
