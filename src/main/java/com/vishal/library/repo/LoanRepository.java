package com.vishal.library.repo;

import com.vishal.library.model.Loan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    List<Loan> findByReturnedOnIsNullOrderByDueOnAsc();

    List<Loan> findAllByOrderByIssuedOnDescIdDesc();

    List<Loan> findByMemberIdOrderByIssuedOnDescIdDesc(Long memberId);

    List<Loan> findByReturnedOnIsNullAndDueOnBeforeOrderByDueOnAsc(LocalDate date);

    List<Loan> findByBookIdAndReturnedOnIsNull(Long bookId);

    long countByReturnedOnIsNull();

    long countByMemberIdAndReturnedOnIsNull(Long memberId);
}
