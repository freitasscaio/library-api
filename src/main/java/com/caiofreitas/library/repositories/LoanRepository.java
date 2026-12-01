package com.caiofreitas.library.repositories;

import com.caiofreitas.library.models.Loan;
import com.caiofreitas.library.models.LoanStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    long countByReaderNameAndLoanStatus(String name, LoanStatus status);

}
