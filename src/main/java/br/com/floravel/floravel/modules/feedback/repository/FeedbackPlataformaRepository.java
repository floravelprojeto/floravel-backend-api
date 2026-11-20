package br.com.floravel.floravel.modules.feedback.repository;

import br.com.floravel.floravel.modules.feedback.model.FeedbackPlataforma;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FeedbackPlataformaRepository extends JpaRepository<FeedbackPlataforma, String> {
    List<FeedbackPlataforma> findByCategoria(String categoria);
    List<FeedbackPlataforma> findAllByOrderByDataEnvioDesc();
}
