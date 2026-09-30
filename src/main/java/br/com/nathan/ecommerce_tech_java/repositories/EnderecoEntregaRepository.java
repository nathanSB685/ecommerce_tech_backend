package br.com.nathan.ecommerce_tech_java.repositories;

import br.com.nathan.ecommerce_tech_java.models.EnderecoEntrega;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EnderecoEntregaRepository extends JpaRepository<EnderecoEntrega, Long> {

    List<EnderecoEntrega> findByUsuarioId(Long usuarioId);

    // Usado para achar o endereço principal atual e desmarcá-lo quando um novo assumir o posto
    Optional<EnderecoEntrega> findByUsuarioIdAndPrincipalTrue(Long usuarioId);

    // Garante que um usuário só acesse/apague o próprio endereço (evita IDOR)
    Optional<EnderecoEntrega> findByIdAndUsuarioId(Long id, Long usuarioId);
}