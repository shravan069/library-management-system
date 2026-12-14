package com.vishal.library.seed;

import com.vishal.library.model.Book;
import com.vishal.library.model.BookKind;
import com.vishal.library.model.Member;
import com.vishal.library.repo.BookRepository;
import com.vishal.library.repo.MemberRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Loads the seed catalogue from classpath:data/catalogue.tsv on first run.
 * Line format: title|author|category|kind|copies  (kind is BOOK, ACADEMIC, MANGA or MANHWA)
 * Lines starting with # are comments.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final BookRepository books;
    private final MemberRepository members;

    public DataSeeder(BookRepository books, MemberRepository members) {
        this.books = books;
        this.members = members;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (books.count() == 0) {
            int loaded = loadCatalogue();
            log.info("Seeded {} titles into the catalogue", loaded);
        } else {
            log.info("Catalogue already has {} titles, skipping seed", books.count());
        }
        if (members.count() == 0) {
            seedMembers();
        }
    }

    private int loadCatalogue() throws Exception {
        ClassPathResource resource = new ClassPathResource("data/catalogue.tsv");
        Set<String> seen = new HashSet<>();
        int loaded = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\|", -1);
                if (parts.length < 4) {
                    log.warn("Skipping malformed catalogue line: {}", line);
                    continue;
                }
                String title = parts[0].trim();
                String author = parts[1].trim();
                String category = parts[2].trim();
                BookKind kind = BookKind.valueOf(parts[3].trim().toUpperCase());
                int copies = parts.length > 4 && !parts[4].isBlank()
                        ? Integer.parseInt(parts[4].trim())
                        : defaultCopies(title, author);

                String key = (title + "::" + author).toLowerCase();
                if (!seen.add(key)) {
                    log.warn("Skipping duplicate title: {} by {}", title, author);
                    continue;
                }
                String code = catalogueCode(kind, loaded + 1);
                books.save(new Book(title, author, category, kind, code, copies));
                loaded++;
            }
        }
        return loaded;
    }

    private String catalogueCode(BookKind kind, int sequence) {
        String prefix = switch (kind) {
            case BOOK -> "BK";
            case ACADEMIC -> "AC";
            case MANGA -> "MG";
            case MANHWA -> "MH";
        };
        return prefix + "-" + String.format("%04d", sequence);
    }

    /** Popular titles get a couple more copies; deterministic so restarts look the same. */
    private int defaultCopies(String title, String author) {
        int hash = Math.abs((title + author).hashCode());
        return 2 + (hash % 4);
    }

    private void seedMembers() {
        List<Member> demo = List.of(
                new Member("Aarav Kumar", "aarav.kumar@example.com", "+91 98400 11001", LocalDate.now().minusMonths(14)),
                new Member("Priya Nair", "priya.nair@example.com", "+91 98400 11002", LocalDate.now().minusMonths(11)),
                new Member("Rahul Menon", "rahul.menon@example.com", "+91 98400 11003", LocalDate.now().minusMonths(9)),
                new Member("Sneha Iyer", "sneha.iyer@example.com", "+91 98400 11004", LocalDate.now().minusMonths(6)),
                new Member("Karthik Raman", "karthik.raman@example.com", "+91 98400 11005", LocalDate.now().minusMonths(4)),
                new Member("Divya Suresh", "divya.suresh@example.com", "+91 98400 11006", LocalDate.now().minusMonths(2)));
        members.saveAll(demo);
        log.info("Seeded {} demo members", demo.size());
    }
}
