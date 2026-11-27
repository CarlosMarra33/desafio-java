package com.desafio.armazem.repositories;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.desafio.armazem.entities.Ingrediente;

import jakarta.persistence.LockModeType;

@Repository
public interface IngredienteRepository extends JpaRepository<Ingrediente, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select i from Ingrediente i where i.id = :id")
	Optional<Ingrediente> findByIdForUpdate(Long id);

	List<Ingrediente> findByQuantidadeGreaterThan(BigDecimal quantidade);

	List<Ingrediente> findByCompartimentoIdAndQuantidadeGreaterThan(Long compartimentoId, BigDecimal quantidade);
}
