package com.vishal.library.repo;

import com.vishal.library.model.Book;
import com.vishal.library.model.BookKind;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    Optional<Book> findByCatalogCode(String catalogCode);

    List<Book> findAllByOrderByTitleAsc();

    List<Book> findByKindOrderByTitleAsc(BookKind kind);

    long countByKind(BookKind kind);

    boolean existsByTitleIgnoreCaseAndAuthorIgnoreCase(String title, String author);

    @Query("""
            select b from Book b
            where (:q = '' or lower(b.title) like lower(concat('%', :q, '%'))
                   or lower(b.author) like lower(concat('%', :q, '%'))
                   or lower(b.catalogCode) like lower(concat('%', :q, '%')))
              and (:kind is null or b.kind = :kind)
              and (:category = '' or b.category = :category)
            order by b.title asc
            """)
    List<Book> search(@Param("q") String q,
                      @Param("kind") BookKind kind,
                      @Param("category") String category);

    @Query("select distinct b.category from Book b order by b.category asc")
    List<String> findDistinctCategories();
}
