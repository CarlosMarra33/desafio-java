package com.desafio.armazem.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.desafio.armazem.entities.Compartimento;

import jakarta.persistence.LockModeType;

@Repository
public interface CompartimentoRepository extends JpaRepository<Compartimento, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Compartimento c where c.id = :id")
	Optional<Compartimento> findByIdForUpdate(Long id);
}
