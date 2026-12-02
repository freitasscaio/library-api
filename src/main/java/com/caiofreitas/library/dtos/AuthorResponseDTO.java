package com.caiofreitas.library.dtos;

public class AuthorResponseDTO {

    private Long id;

    private String name;

    private String nationality;

    public AuthorResponseDTO(Long id, String name, String nationality) {
        this.id = id;
        this.name = name;
        this.nationality = nationality;
    }

    public Long getId() {
        return id;
    }

    public String getNationality() {
        return nationality;
    }

    public String getName() {
        return name;
    }
}
