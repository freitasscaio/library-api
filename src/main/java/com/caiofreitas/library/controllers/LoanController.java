package com.caiofreitas.library.controllers;

import com.caiofreitas.library.dtos.LoanRequestDTO;
import com.caiofreitas.library.dtos.LoanResponseDTO;
import com.caiofreitas.library.models.LoanStatus;
import com.caiofreitas.library.services.LoanService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<LoanResponseDTO> getLoanById(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(loanService.findById(id));
    }

    @GetMapping("/late")
    public ResponseEntity<List<LoanResponseDTO>> getLoanByLate() {
        return ResponseEntity.status(HttpStatus.OK).body(loanService.searchDelayed());
    }

    @GetMapping
    public ResponseEntity<List<LoanResponseDTO>> findAll(@RequestParam(required = false) LoanStatus status) {
        return ResponseEntity.status(HttpStatus.OK).body(loanService.findAll(status));
    }

    @PostMapping
    public ResponseEntity<LoanResponseDTO> saveLoan(@RequestBody @Valid LoanRequestDTO loanRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(loanService.perform(loanRequestDTO));
    }

    @PutMapping("/{id}/return")
    public ResponseEntity<LoanResponseDTO> returnLoan(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(loanService.returnBook(id));
    }


}
