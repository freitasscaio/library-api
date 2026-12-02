package com.caiofreitas.library.repositories;

import com.caiofreitas.library.models.Author;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthorRepository extends JpaRepository<Author, Long> {
}
