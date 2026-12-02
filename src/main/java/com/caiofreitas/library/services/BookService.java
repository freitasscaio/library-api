package com.caiofreitas.library.services;

import com.caiofreitas.library.dtos.BookRequestDTO;
import com.caiofreitas.library.dtos.BookResponseDTO;
import com.caiofreitas.library.exceptions.BusinessException;
import com.caiofreitas.library.exceptions.ResourceNotFoundException;
import com.caiofreitas.library.models.Author;
import com.caiofreitas.library.models.Book;
import com.caiofreitas.library.models.LoanStatus;
import com.caiofreitas.library.repositories.BookRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class BookService {

    private final BookRepository bookRepository;
    private final AuthorService authorService;

    public BookService(BookRepository bookRepository, AuthorService authorService) {
        this.bookRepository = bookRepository;
        this.authorService = authorService;
    }

    public BookResponseDTO insert(BookRequestDTO bookRequestDTO) {
        if (bookRepository.existsByIsbn(bookRequestDTO.getIsbn())) {
            throw new BusinessException("ISBN " + bookRequestDTO.getIsbn() + " já existente");
        }
        Author author = authorService.findEntityById(bookRequestDTO.getAuthorId());

        Book book = new Book(null, bookRequestDTO.getTitle(), bookRequestDTO.getIsbn(), bookRequestDTO.getYearOfPublication(),
                bookRequestDTO.getTotalQuantity(), bookRequestDTO.getTotalQuantity(), author);

        var savedBook = bookRepository.save(book);
        return new BookResponseDTO(savedBook.getId(), savedBook.getIsbn(), savedBook.getTitle(), savedBook.getYearOfPublication(),
                savedBook.getTotalQuantity(), savedBook.getAvailableQuantity(), savedBook.getAutor().getName());
    }

    public List<BookResponseDTO> findAll(Boolean available) {
        List<Book> books = bookRepository.findAll();
        List<BookResponseDTO> bookResponseDTOS = new ArrayList<>();
        for (Book b : books) {
            if (available == null || available && b.isAvailable() || !available && b.getAvailableQuantity() == 0) {
                bookResponseDTOS.add(new BookResponseDTO(b.getId(), b.getIsbn(), b.getTitle(), b.getYearOfPublication(),
                        b.getTotalQuantity(), b.getAvailableQuantity(), b.getAutor().getName()));
            }
        }

        return bookResponseDTOS;
    }

    public BookResponseDTO findById(Long id) {
        Book book = findEntityById(id);
        return new BookResponseDTO(book.getId(), book.getIsbn(), book.getTitle(), book.getYearOfPublication(),
                book.getTotalQuantity(), book.getAvailableQuantity(), book.getAutor().getName());
    }

    @Transactional
    public BookResponseDTO update(Long id, BookRequestDTO bookRequestDTO) {
        Book book = findEntityById(id);

        if (!book.getIsbn().equals(bookRequestDTO.getIsbn())) {
            throw new BusinessException("ISBN não pode ser alterado depois do cadastro");
        }

        int borrowed = book.getTotalQuantity() - book.getAvailableQuantity();
        int available = bookRequestDTO.getTotalQuantity() - borrowed;

        if (available < 0) {
            throw new BusinessException("Total não pode ser menor que a quantidade emprestada");
        }

        book.setAutor(authorService.findEntityById(bookRequestDTO.getAuthorId()));
        book.setTitle(bookRequestDTO.getTitle());
        book.setYearOfPublication(bookRequestDTO.getYearOfPublication());
        book.setAvailableQuantity(available);
        book.setTotalQuantity(bookRequestDTO.getTotalQuantity());

        Book savedBook = bookRepository.save(book);

        return new BookResponseDTO(savedBook.getId(), savedBook.getIsbn(), savedBook.getTitle(), savedBook.getYearOfPublication(),
                savedBook.getTotalQuantity(), savedBook.getAvailableQuantity(), savedBook.getAutor().getName());
    }

    @Transactional
    public void delete(Long id) {
        Book book = findEntityById(id);
        if (book.getLoans().stream().anyMatch(l -> l.getLoanStatus().equals(LoanStatus.ACTIVE))) {
            throw new BusinessException("Livro tem um empréstimo ativo, não pode ser deletado");
        }
        bookRepository.delete(book);
    }


    public Book findEntityById(Long id) {
        return bookRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Livro com o id " + id + " não encontrado."));
    }

}
