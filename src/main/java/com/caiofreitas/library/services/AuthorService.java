package com.caiofreitas.library.services;

import com.caiofreitas.library.dtos.AutorRequestDTO;
import com.caiofreitas.library.dtos.AutorResponseDTO;
import com.caiofreitas.library.models.Autor;
import com.caiofreitas.library.repositories.AutorRepository;
import com.caiofreitas.library.exceptions.BusinessException;
import com.caiofreitas.library.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class AutorService {

    private final AutorRepository autorRepository;

    public AutorService(AutorRepository autorRepository) {
        this.autorRepository = autorRepository;
    }

    public AutorResponseDTO insert(AutorRequestDTO autorRequestDTO){
        Autor autor = new Autor(null, autorRequestDTO.getName(), autorRequestDTO.getNationality());
        var savedAutor = autorRepository.save(autor);
        return new AutorResponseDTO(savedAutor.getId(),  savedAutor.getName(), savedAutor.getNationality());
    }

    public List<AutorResponseDTO> findAll(){
        List<Autor> autores = autorRepository.findAll();
        List<AutorResponseDTO> autorResponseDTOs = new ArrayList<>();
        for(Autor a : autores){
            autorResponseDTOs.add(new AutorResponseDTO(a.getId(), a.getName(), a.getNationality()));
        }

        return autorResponseDTOs;
    }

    public AutorResponseDTO findById(Long id){
        Autor autor = findEntityById(id);
        return new AutorResponseDTO(autor.getId(), autor.getName(), autor.getNationality());
    }

    @Transactional
    public AutorResponseDTO update(Long id, AutorRequestDTO autorRequestDTO){
        Autor autor = findEntityById(id);

        autor.setName(autorRequestDTO.getName());
        autor.setNationality(autorRequestDTO.getNationality());

        Autor saved = autorRepository.save(autor);

        return new AutorResponseDTO(saved.getId(), saved.getName(), saved.getNationality());
    }

    @Transactional
    public void delete(Long id){
        Autor autor = findEntityById(id);
        if(!autor.getBooks().isEmpty()){
            throw new BusinessException("Autor " + id + " possui livros, não pode ser deletado");
        }

        autorRepository.delete(autor);
    }

    public Autor findEntityById(Long id){
        return autorRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Autor não encontrado: " + id));
    }

}


