package com.vishal.library.web;

import com.vishal.library.model.Book;
import com.vishal.library.model.BookKind;
import com.vishal.library.service.LibraryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/books")
public class BookController {

    private static final int PAGE_SIZE = 20;

    private final LibraryService library;

    public BookController(LibraryService library) {
        this.library = library;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) BookKind kind,
                       @RequestParam(required = false) String category,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        List<Book> results = library.search(q, kind, category);
        int totalPages = Math.max(1, (int) Math.ceil(results.size() / (double) PAGE_SIZE));
        int current = Math.min(Math.max(page, 0), totalPages - 1);
        int from = current * PAGE_SIZE;
        int to = Math.min(from + PAGE_SIZE, results.size());

        model.addAttribute("books", from < to ? results.subList(from, to) : List.<Book>of());
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("kind", kind);
        model.addAttribute("category", category == null ? "" : category);
        model.addAttribute("kinds", BookKind.values());
        model.addAttribute("categories", library.categories());
        model.addAttribute("page", current);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("resultCount", results.size());
        model.addAttribute("totalTitles", library.allBooks().size());
        return "books/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Book book = library.getBook(id);
        model.addAttribute("book", book);
        model.addAttribute("members", library.allMembers());
        model.addAttribute("loanDays", library.getLoanDays());
        return "books/detail";
    }

    @GetMapping("/new")
    public String form(Model model) {
        model.addAttribute("kinds", BookKind.values());
        model.addAttribute("categories", library.categories());
        return "books/form";
    }

    @PostMapping
    public String create(@RequestParam String title,
                         @RequestParam String author,
                         @RequestParam String category,
                         @RequestParam BookKind kind,
                         @RequestParam(defaultValue = "1") int copies,
                         RedirectAttributes redirect) {
        try {
            Book saved = library.addBook(title, author, category, kind, copies);
            redirect.addFlashAttribute("message",
                    "Added \"" + saved.getTitle() + "\" (" + saved.getCatalogCode() + ") to the catalogue.");
            return "redirect:/books/" + saved.getId();
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/books/new";
        }
    }

    @PostMapping("/{id}/issue")
    public String issue(@PathVariable Long id,
                        @RequestParam Long memberId,
                        RedirectAttributes redirect) {
        try {
            var loan = library.issue(id, memberId);
            redirect.addFlashAttribute("message", "\"" + loan.getBook().getTitle() + "\" issued to "
                    + loan.getMember().getName() + ", due " + loan.getDueOn() + ".");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/books/" + id;
    }
}
