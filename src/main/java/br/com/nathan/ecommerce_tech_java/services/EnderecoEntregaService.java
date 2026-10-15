package br.com.nathan.ecommerce_tech_java.services;

import br.com.nathan.ecommerce_tech_java.dtos.EnderecoEntregaRegistroDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException;
import br.com.nathan.ecommerce_tech_java.models.Endereco;
import br.com.nathan.ecommerce_tech_java.models.EnderecoEntrega;
import br.com.nathan.ecommerce_tech_java.models.Usuario;
import br.com.nathan.ecommerce_tech_java.repositories.EnderecoEntregaRepository;
import br.com.nathan.ecommerce_tech_java.repositories.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Todos os métodos recebem o e-mail do usuário AUTENTICADO (vindo do token),
// nunca um id vindo da URL. Assim ninguém consegue mexer nos dados de outro usuário.
@Service
public class EnderecoEntregaService {

    private final EnderecoEntregaRepository repository;
    private final UsuarioRepository usuarioRepository;

    public EnderecoEntregaService(EnderecoEntregaRepository repository, UsuarioRepository usuarioRepository) {
        this.repository = repository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public EnderecoEntrega cadastrar(String emailUsuario, EnderecoEntregaRegistroDTO dto) {
        Usuario usuario = buscarUsuario(emailUsuario);
        Long usuarioId = usuario.getId();

        boolean primeiroEndereco = repository.findByUsuarioId(usuarioId).isEmpty();
        boolean serahPrincipal = dto.principal() || primeiroEndereco; // o primeiro endereço sempre é o principal

        if (serahPrincipal) {
            desmarcarPrincipalAtual(usuarioId);
        }

        EnderecoEntrega novo = new EnderecoEntrega();
        novo.setUsuario(usuario);
        novo.setEndereco(paraEndereco(dto));
        novo.setPrincipal(serahPrincipal);

        return repository.save(novo);
    }

    public List<EnderecoEntrega> listar(String emailUsuario) {
        return repository.findByUsuarioId(buscarUsuario(emailUsuario).getId());
    }

    @Transactional
    public void deletar(String emailUsuario, Long enderecoId) {
        Long usuarioId = buscarUsuario(emailUsuario).getId();

        // Filtra pelo dono: se o endereço existir mas for de outro usuário,
        // responde "não encontrado" em vez de revelar que ele existe
        EnderecoEntrega endereco = repository.findByIdAndUsuarioId(enderecoId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Endereço não encontrado: " + enderecoId));

        repository.delete(endereco);

        // Se apagou o principal e ainda sobrou algum, promove outro para principal
        if (endereco.isPrincipal()) {
            repository.findByUsuarioId(usuarioId).stream().findFirst()
                    .ifPresent(outro -> {
                        outro.setPrincipal(true);
                        repository.save(outro);
                    });
        }
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }

    private void desmarcarPrincipalAtual(Long usuarioId) {
        repository.findByUsuarioIdAndPrincipalTrue(usuarioId).ifPresent(atual -> {
            atual.setPrincipal(false);
            repository.save(atual);
        });
    }

    private Endereco paraEndereco(EnderecoEntregaRegistroDTO dto) {
        Endereco endereco = new Endereco();
        endereco.setLogradouro(dto.endereco().logradouro());
        endereco.setComplemento(dto.endereco().complemento());
        endereco.setNumero(dto.endereco().numero());
        endereco.setBairro(dto.endereco().bairro());
        endereco.setCidade(dto.endereco().cidade());
        endereco.setEstado(dto.endereco().estado());
        endereco.setCep(dto.endereco().cep());
        return endereco;
    }
}