package br.com.floravel.floravel.modules.pagamento.repository;

import br.com.floravel.floravel.modules.pagamento.model.TransacaoPagamento;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TransacaoPagamentoRepository extends JpaRepository<TransacaoPagamento, String> {
    Optional<TransacaoPagamento> findByIdTransacaoGateway(String idTransacaoGateway);
    boolean existsByIdTransacaoGateway(String idTransacaoGateway);
}
