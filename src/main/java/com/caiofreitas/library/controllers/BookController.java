package com.caiofreitas.library.controllers;

import com.caiofreitas.library.dtos.BookRequestDTO;
import com.caiofreitas.library.dtos.BookResponseDTO;
import com.caiofreitas.library.services.BookService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/books")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(bookService.findById(id));
    }

    @GetMapping
    public ResponseEntity<List<BookResponseDTO>> findAll(@RequestParam(required = false) Boolean available) {
        return ResponseEntity.status(HttpStatus.OK).body(bookService.findAll(available));
    }

    @PostMapping
    public ResponseEntity<BookResponseDTO> save(@RequestBody @Valid BookRequestDTO bookRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookService.insert(bookRequestDTO));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BookResponseDTO> update(@PathVariable Long id,
                                                  @RequestBody @Valid BookRequestDTO bookRequestDTO) {
        return ResponseEntity.status(HttpStatus.OK).body(bookService.update(id, bookRequestDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        bookService.delete(id);
        return ResponseEntity.noContent().build();
    }

}
