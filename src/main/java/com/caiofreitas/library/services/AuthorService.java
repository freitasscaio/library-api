package com.caiofreitas.library.services;

import com.caiofreitas.library.dtos.AuthorRequestDTO;
import com.caiofreitas.library.dtos.AuthorResponseDTO;
import com.caiofreitas.library.models.Author;
import com.caiofreitas.library.repositories.AuthorRepository;
import com.caiofreitas.library.exceptions.BusinessException;
import com.caiofreitas.library.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class AuthorService {

    private final AuthorRepository authorRepository;

    public AuthorService(AuthorRepository authorRepository) {
        this.authorRepository = authorRepository;
    }

    public AuthorResponseDTO insert(AuthorRequestDTO authorRequestDTO){
        Author author = new Author(null, authorRequestDTO.getName(), authorRequestDTO.getNationality());
        var savedAutor = authorRepository.save(author);
        return new AuthorResponseDTO(savedAutor.getId(),  savedAutor.getName(), savedAutor.getNationality());
    }

    public List<AuthorResponseDTO> findAll(){
        List<Author> autores = authorRepository.findAll();
        List<AuthorResponseDTO> authorResponseDTOS = new ArrayList<>();
        for(Author a : autores){
            authorResponseDTOS.add(new AuthorResponseDTO(a.getId(), a.getName(), a.getNationality()));
        }

        return authorResponseDTOS;
    }

    public AuthorResponseDTO findById(Long id){
        Author author = findEntityById(id);
        return new AuthorResponseDTO(author.getId(), author.getName(), author.getNationality());
    }

    @Transactional
    public AuthorResponseDTO update(Long id, AuthorRequestDTO authorRequestDTO){
        Author author = findEntityById(id);

        author.setName(authorRequestDTO.getName());
        author.setNationality(authorRequestDTO.getNationality());

        Author saved = authorRepository.save(author);

        return new AuthorResponseDTO(saved.getId(), saved.getName(), saved.getNationality());
    }

    @Transactional
    public void delete(Long id){
        Author author = findEntityById(id);
        if(!author.getBooks().isEmpty()){
            throw new BusinessException("Autor " + id + " possui livros, não pode ser deletado");
        }

        authorRepository.delete(author);
    }

    public Author findEntityById(Long id){
        return authorRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Autor não encontrado: " + id));
    }

}


