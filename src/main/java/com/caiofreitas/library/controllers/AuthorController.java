package com.caiofreitas.library.controllers;

import com.caiofreitas.library.dtos.AuthorRequestDTO;
import com.caiofreitas.library.dtos.AuthorResponseDTO;
import com.caiofreitas.library.services.AuthorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/authors")
public class AuthorController {

    private final AuthorService authorService;

    public AuthorController(AuthorService authorService) {
        this.authorService = authorService;
    }

    @GetMapping
    public ResponseEntity<List<AuthorResponseDTO>> findAll() {
        return ResponseEntity.status(HttpStatus.OK).body(authorService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AuthorResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(authorService.findById(id));
    }

    @PostMapping
    public ResponseEntity<AuthorResponseDTO> save(@RequestBody @Valid AuthorRequestDTO authorRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authorService.insert(authorRequestDTO));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AuthorResponseDTO> update(@PathVariable Long id, @RequestBody @Valid AuthorRequestDTO authorRequestDTO) {
        return ResponseEntity.status(HttpStatus.OK).body(authorService.update(id, authorRequestDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        authorService.delete(id);
        return ResponseEntity.noContent().build();
    }

}
