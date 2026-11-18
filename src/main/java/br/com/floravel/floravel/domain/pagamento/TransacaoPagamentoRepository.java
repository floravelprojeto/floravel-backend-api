package br.com.floravel.floravel.domain.pagamento;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TransacaoPagamentoRepository extends JpaRepository<TransacaoPagamento, String> {
    Optional<TransacaoPagamento> findByIdTransacaoGateway(String idTransacaoGateway);
    boolean existsByIdTransacaoGateway(String idTransacaoGateway);
}
