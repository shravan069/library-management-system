package com.vishal.library.service;

import com.vishal.library.model.Book;
import com.vishal.library.model.BookKind;
import com.vishal.library.model.Loan;
import com.vishal.library.model.Member;
import com.vishal.library.repo.BookRepository;
import com.vishal.library.repo.LoanRepository;
import com.vishal.library.repo.MemberRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class LibraryService {

    private final BookRepository books;
    private final MemberRepository members;
    private final LoanRepository loans;

    @Value("${library.loan.days:14}")
    private int loanDays;

    @Value("${library.fine.per-day:5}")
    private long finePerDay;

    public LibraryService(BookRepository books, MemberRepository members, LoanRepository loans) {
        this.books = books;
        this.members = members;
        this.loans = loans;
    }

    public int getLoanDays() {
        return loanDays;
    }

    public long getFinePerDay() {
        return finePerDay;
    }

    // ---------------------------------------------------------------- catalogue

    public List<Book> search(String q, BookKind kind, String category) {
        return books.search(q == null ? "" : q.trim(), kind, category == null ? "" : category.trim());
    }

    public List<Book> allBooks() {
        return books.findAllByOrderByTitleAsc();
    }

    public Book getBook(Long id) {
        return books.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No book with id " + id));
    }

    public List<String> categories() {
        return books.findDistinctCategories();
    }

    @Transactional
    public Book addBook(String title, String author, String category, BookKind kind, int copies) {
        String cleanTitle = title == null ? "" : title.trim();
        String cleanAuthor = author == null ? "" : author.trim();
        String cleanCategory = category == null ? "" : category.trim();
        if (cleanTitle.isEmpty()) {
            throw new IllegalArgumentException("Title is required.");
        }
        if (cleanAuthor.isEmpty()) {
            throw new IllegalArgumentException("Author is required.");
        }
        if (cleanCategory.isEmpty()) {
            throw new IllegalArgumentException("Category is required.");
        }
        if (kind == null) {
            throw new IllegalArgumentException("Shelf (kind) is required.");
        }
        if (copies < 1 || copies > 999) {
            throw new IllegalArgumentException("Copies must be between 1 and 999.");
        }
        if (books.existsByTitleIgnoreCaseAndAuthorIgnoreCase(cleanTitle, cleanAuthor)) {
            throw new IllegalArgumentException("\"" + cleanTitle + "\" by " + cleanAuthor + " is already in the catalogue.");
        }
        Book book = new Book(cleanTitle, cleanAuthor, cleanCategory, kind,
                nextCatalogCode(kind), copies);
        return books.save(book);
    }

    private String nextCatalogCode(BookKind kind) {
        String prefix = switch (kind) {
            case BOOK -> "BK";
            case ACADEMIC -> "AC";
            case MANGA -> "MG";
            case MANHWA -> "MH";
        };
        long n = books.countByKind(kind) + 1;
        String code = prefix + "-" + String.format("%04d", n);
        while (books.findByCatalogCode(code).isPresent()) {
            n++;
            code = prefix + "-" + String.format("%04d", n);
        }
        return code;
    }

    // ------------------------------------------------------------------ members

    public List<Member> allMembers() {
        return members.findAllByOrderByNameAsc();
    }

    public Member getMember(Long id) {
        return members.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No member with id " + id));
    }

    @Transactional
    public Member addMember(String name, String email, String phone) {
        String cleanName = name == null ? "" : name.trim();
        String cleanEmail = email == null ? "" : email.trim();
        if (cleanName.isEmpty()) {
            throw new IllegalArgumentException("Member name is required.");
        }
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            throw new IllegalArgumentException("A valid email is required.");
        }
        if (members.findByEmailIgnoreCase(cleanEmail).isPresent()) {
            throw new IllegalArgumentException(cleanEmail + " is already registered.");
        }
        return members.save(new Member(cleanName, cleanEmail,
                phone == null ? "" : phone.trim(), LocalDate.now()));
    }

    // -------------------------------------------------------------------- loans

    @Transactional
    public Loan issue(Long bookId, Long memberId) {
        Book book = getBook(bookId);
        Member member = getMember(memberId);
        if (!member.isActive()) {
            throw new IllegalArgumentException(member.getName() + " is not an active member.");
        }
        if (book.getAvailableCopies() <= 0) {
            throw new IllegalArgumentException("All copies of \"" + book.getTitle() + "\" are currently on loan.");
        }
        boolean alreadyHas = loans.findByBookIdAndReturnedOnIsNull(bookId).stream()
                .anyMatch(l -> l.getMember().getId().equals(memberId));
        if (alreadyHas) {
            throw new IllegalArgumentException(member.getName() + " already has a copy of this title out.");
        }
        LocalDate today = LocalDate.now();
        Loan loan = new Loan(book, member, today, today.plusDays(loanDays));
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        books.save(book);
        return loans.save(loan);
    }

    @Transactional
    public Loan returnLoan(Long loanId) {
        Loan loan = loans.findById(loanId)
                .orElseThrow(() -> new IllegalArgumentException("No loan with id " + loanId));
        if (loan.isReturned()) {
            throw new IllegalArgumentException("That loan was already closed on " + loan.getReturnedOn() + ".");
        }
        LocalDate today = LocalDate.now();
        loan.setReturnedOn(today);
        long lateDays = today.isAfter(loan.getDueOn())
                ? ChronoUnit.DAYS.between(loan.getDueOn(), today)
                : 0;
        loan.setFineAmount(lateDays * finePerDay);
        Book book = loan.getBook();
        if (book.getAvailableCopies() < book.getTotalCopies()) {
            book.setAvailableCopies(book.getAvailableCopies() + 1);
            books.save(book);
        }
        return loans.save(loan);
    }

    public List<Loan> activeLoans() {
        return loans.findByReturnedOnIsNullOrderByDueOnAsc();
    }

    public List<Loan> allLoans() {
        return loans.findAllByOrderByIssuedOnDescIdDesc();
    }

    public List<Loan> loansForMember(Long memberId) {
        return loans.findByMemberIdOrderByIssuedOnDescIdDesc(memberId);
    }

    public List<Loan> overdueLoans() {
        return loans.findByReturnedOnIsNullAndDueOnBeforeOrderByDueOnAsc(LocalDate.now());
    }

    public long activeLoanCount() {
        return loans.countByReturnedOnIsNull();
    }

    public long activeLoanCountForMember(Long memberId) {
        return loans.countByMemberIdAndReturnedOnIsNull(memberId);
    }

    /** Estimated fine if the copy came back today. */
    public long estimatedFine(Loan loan) {
        return loan.getDaysOverdue() * finePerDay;
    }

    public Stats stats() {
        List<Book> all = books.findAll();
        long titles = all.size();
        long copies = all.stream().mapToLong(Book::getTotalCopies).sum();
        long available = all.stream().mapToLong(Book::getAvailableCopies).sum();
        long manga = all.stream().filter(b -> b.getKind() == BookKind.MANGA).count();
        long manhwa = all.stream().filter(b -> b.getKind() == BookKind.MANHWA).count();
        long academic = all.stream().filter(b -> b.getKind() == BookKind.ACADEMIC).count();
        return new Stats(titles, copies, available, members.count(),
                loans.countByReturnedOnIsNull(), overdueLoans().size(),
                manga, manhwa, academic);
    }

    public record Stats(long titles, long copies, long availableCopies, long members,
                        long onLoan, long overdue, long manga, long manhwa, long academic) {
    }
}
