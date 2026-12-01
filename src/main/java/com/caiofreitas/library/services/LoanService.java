package com.caiofreitas.library.services;

import com.caiofreitas.library.dtos.LoanRequestDTO;
import com.caiofreitas.library.dtos.LoanResponseDTO;
import com.caiofreitas.library.exceptions.BusinessException;
import com.caiofreitas.library.exceptions.ResourceNotFoundException;
import com.caiofreitas.library.models.Book;
import com.caiofreitas.library.models.Loan;
import com.caiofreitas.library.models.LoanStatus;
import com.caiofreitas.library.repositories.LoanRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class LoanService {

    private final LoanRepository loanRepository;
    private final BookService bookService;

    public LoanService(LoanRepository loanRepository, BookService bookService) {
        this.loanRepository = loanRepository;
        this.bookService = bookService;
    }

    public List<LoanResponseDTO> findAll(LoanStatus status) {
        List<Loan> loans = loanRepository.findAll();
        List<LoanResponseDTO> loanResponseDTOs = new ArrayList<>();
        for (Loan l : loans) {
            if (status == null || l.getLoanStatus() == status) {
                loanResponseDTOs.add(new LoanResponseDTO(l.getId(), l.getBook().getTitle(), l.getReaderName(), l.getLoanDate(),
                        l.getExpectedReturnDate(), l.getReturnDate(), l.getLoanStatus(), l.calculateFine()));
            }
        }
        return loanResponseDTOs;
    }

    public LoanResponseDTO findById(Long id) {
        Loan loan = findEntityById(id);
        return new LoanResponseDTO(loan.getId(), loan.getBook().getTitle(), loan.getReaderName(), loan.getLoanDate(),
                loan.getExpectedReturnDate(), loan.getReturnDate(), loan.getLoanStatus(), loan.calculateFine());
    }

    public List<LoanResponseDTO> searchDelayed() {
        List<Loan> loans = loanRepository.findAll().stream().filter(Loan::isLate).toList();
        List<LoanResponseDTO> loansDTO = new ArrayList<>();
        for (Loan l : loans) {
            loansDTO.add(new LoanResponseDTO(l.getId(), l.getBook().getTitle(), l.getReaderName(), l.getLoanDate(), l.getExpectedReturnDate(),
                    l.getReturnDate(), l.getLoanStatus(), l.calculateFine()));
        }
        return loansDTO;
    }

    @Transactional
    public LoanResponseDTO perform(LoanRequestDTO loanRequestDTO) {
        Book book = bookService.findEntityById(loanRequestDTO.getBookId());
        long active = loanRepository.countByReaderNameAndLoanStatus(loanRequestDTO.getReaderName(), LoanStatus.ACTIVE);
        if (active >= 3) {
            throw new BusinessException("Leitor " + loanRequestDTO.getReaderName() + " já possui 3 empréstimos");
        }
        book.removeCopy();

        LocalDate today = LocalDate.now();
        Loan loan = new Loan(LoanStatus.ACTIVE, null, today.plusDays(7),
                loanRequestDTO.getReaderName(), today, null, book);

        Loan saved = loanRepository.save(loan);
        return new LoanResponseDTO(saved.getId(), saved.getBook().getTitle(), saved.getReaderName(),
                saved.getLoanDate(), saved.getExpectedReturnDate(), saved.getReturnDate(), saved.getLoanStatus(), saved.calculateFine());

    }

    @Transactional
    public LoanResponseDTO returnBook(Long id) {
        Loan loan = findEntityById(id);

        if (loan.getLoanStatus() != LoanStatus.ACTIVE) {
            throw new BusinessException("Empréstimo " + id + " já foi devolvido");
        }

        loan.setReturnDate(LocalDate.now());
        loan.setLoanStatus(LoanStatus.RETURNED);

        loan.getBook().returnCopy();

        Loan saved = loanRepository.save(loan);

        return new LoanResponseDTO(saved.getId(), saved.getBook().getTitle(), saved.getReaderName(), saved.getLoanDate(),
                saved.getExpectedReturnDate(), saved.getReturnDate(), saved.getLoanStatus(), saved.calculateFine());

    }

    public Loan findEntityById(Long id) {
        return loanRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Emprestimo com o id " + id + " não encontrado"));
    }

}
