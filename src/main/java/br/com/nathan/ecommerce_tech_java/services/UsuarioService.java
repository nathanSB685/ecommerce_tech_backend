package br.com.nathan.ecommerce_tech_java.services;

import br.com.nathan.ecommerce_tech_java.dtos.UsuarioRegistroDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.ConflitoException;
import br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException;
import br.com.nathan.ecommerce_tech_java.models.Usuario;
import br.com.nathan.ecommerce_tech_java.repositories.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Usuario cadastrarUsuario(UsuarioRegistroDTO dto) {

        if (repository.existsByCpf(dto.cpf())) {
            throw new ConflitoException("Este CPF já está cadastrado no sistema.");
        }
        if (repository.existsByEmail(dto.email())) {
            throw new ConflitoException("Este e-mail já está em uso.");
        }

        Usuario novoUsuario = new Usuario();
        novoUsuario.setNome(dto.nome());
        novoUsuario.setCpf(dto.cpf());
        novoUsuario.setEmail(dto.email());
        novoUsuario.setCelular(dto.celular());
        novoUsuario.setSenha(passwordEncoder.encode(dto.senha()));

        return repository.save(novoUsuario);
    }

    // Usado pelas rotas "me": o e-mail vem do token, nunca da URL
    public Usuario buscarPorEmail(String email) {
        return repository.findByEmail(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }

    @Transactional
    public void deletarPorEmail(String email) {
        repository.delete(buscarPorEmail(email));
    }

    // Usado apenas pelas rotas de ADMIN
    public Usuario buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + id));
    }

    @Transactional
    public void deletar(Long id) {
        if (!repository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Usuário não encontrado: " + id);
        }
        repository.deleteById(id);
    }
}