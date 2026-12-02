package br.com.nathan.ecommerce_tech_java.services;

import br.com.nathan.ecommerce_tech_java.dtos.UsuarioRegistroDTO;
import br.com.nathan.ecommerce_tech_java.exceptions.ConflitoException;
import br.com.nathan.ecommerce_tech_java.models.Usuario;
import br.com.nathan.ecommerce_tech_java.repositories.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes do UsuarioService")
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    private UsuarioRegistroDTO dtoValido;

    @BeforeEach
    void setUp() {
        dtoValido = new UsuarioRegistroDTO(
                "João Silva",
                "12345678901",
                "joao@email.com",
                "11999999999",
                "SenhaForte@123"
        );
    }

    @Nested
    @DisplayName("Cadastrar usuário")
    class CadastrarUsuario {

        @Test
        @DisplayName("Deve cadastrar usuário com sucesso quando dados são válidos")
        void deveCadastrarUsuarioComSucesso() {
            // Given
            when(repository.existsByCpf(anyString())).thenReturn(false);
            when(repository.existsByEmail(anyString())).thenReturn(false);
            when(passwordEncoder.encode(anyString())).thenReturn("senhaHasheada");
            when(repository.save(any(Usuario.class))).thenAnswer(invocation -> {
                Usuario u = invocation.getArgument(0);
                u.setId(1L);
                return u;
            });

            // When
            Usuario usuarioCadastrado = usuarioService.cadastrarUsuario(dtoValido);

            // Then
            assertThat(usuarioCadastrado).isNotNull();
            assertThat(usuarioCadastrado.getId()).isEqualTo(1L);
            assertThat(usuarioCadastrado.getNome()).isEqualTo("João Silva");
            assertThat(usuarioCadastrado.getCpf()).isEqualTo("12345678901");
            assertThat(usuarioCadastrado.getEmail()).isEqualTo("joao@email.com");
            assertThat(usuarioCadastrado.getCelular()).isEqualTo("11999999999");
            assertThat(usuarioCadastrado.getSenha()).isEqualTo("senhaHasheada");
            assertThat(usuarioCadastrado.getRole()).isEqualTo(br.com.nathan.ecommerce_tech_java.models.Role.CLIENTE);

            verify(repository).existsByCpf("12345678901");
            verify(repository).existsByEmail("joao@email.com");
            verify(passwordEncoder).encode("SenhaForte@123");
            verify(repository).save(any(Usuario.class));
        }

        @Test
        @DisplayName("Deve lançar ConflitoException quando CPF já existe")
        void deveLancarExcecaoQuandoCpfJaExiste() {
            // Given
            when(repository.existsByCpf("12345678901")).thenReturn(true);

            // When / Then
            assertThatThrownBy(() -> usuarioService.cadastrarUsuario(dtoValido))
                    .isInstanceOf(ConflitoException.class)
                    .hasMessage("Este CPF já está cadastrado no sistema.");

            verify(repository).existsByCpf("12345678901");
            verify(repository, never()).existsByEmail(anyString());
            verify(repository, never()).save(any(Usuario.class));
        }

        @Test
        @DisplayName("Deve lançar ConflitoException quando e-mail já existe")
        void deveLancarExcecaoQuandoEmailJaExiste() {
            // Given
            when(repository.existsByCpf(anyString())).thenReturn(false);
            when(repository.existsByEmail("joao@email.com")).thenReturn(true);

            // When / Then
            assertThatThrownBy(() -> usuarioService.cadastrarUsuario(dtoValido))
                    .isInstanceOf(ConflitoException.class)
                    .hasMessage("Este e-mail já está em uso.");

            verify(repository).existsByCpf("12345678901");
            verify(repository).existsByEmail("joao@email.com");
            verify(repository, never()).save(any(Usuario.class));
        }

        @Test
        @DisplayName("Deve salvar usuário com senha codificada")
        void deveSalvarUsuarioComSenhaCodificada() {
            // Given
            when(repository.existsByCpf(anyString())).thenReturn(false);
            when(repository.existsByEmail(anyString())).thenReturn(false);
            when(passwordEncoder.encode("SenhaForte@123")).thenReturn("$2a$10$hashedPassword");
            when(repository.save(any(Usuario.class))).thenAnswer(invocation -> {
                Usuario u = invocation.getArgument(0);
                u.setId(1L);
                return u;
            });

            // When
            usuarioService.cadastrarUsuario(dtoValido);

            // Then
            ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
            verify(repository).save(captor.capture());

            Usuario salvo = captor.getValue();
            assertThat(salvo.getSenha()).isEqualTo("$2a$10$hashedPassword");
            assertThat(salvo.getSenha()).isNotEqualTo("SenhaForte@123");
        }

        @Test
        @DisplayName("Deve definir role padrão como CLIENTE")
        void deveDefinirRolePadraoComoCliente() {
            // Given
            when(repository.existsByCpf(anyString())).thenReturn(false);
            when(repository.existsByEmail(anyString())).thenReturn(false);
            when(passwordEncoder.encode(anyString())).thenReturn("hashed");
            when(repository.save(any(Usuario.class))).thenAnswer(invocation -> {
                Usuario u = invocation.getArgument(0);
                u.setId(1L);
                return u;
            });

            // When
            Usuario usuario = usuarioService.cadastrarUsuario(dtoValido);

            // Then
            assertThat(usuario.getRole()).isEqualTo(br.com.nathan.ecommerce_tech_java.models.Role.CLIENTE);
        }
    }

    @Nested
    @DisplayName("Buscar usuário por e-mail")
    class BuscarPorEmail {

        @Test
        @DisplayName("Deve retornar usuário quando encontrado")
        void deveRetornarUsuarioQuandoEncontrado() {
            // Given
            Usuario usuario = new Usuario();
            usuario.setId(1L);
            usuario.setEmail("joao@email.com");
            usuario.setNome("João Silva");

            when(repository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));

            // When
            Usuario resultado = usuarioService.buscarPorEmail("joao@email.com");

            // Then
            assertThat(resultado).isEqualTo(usuario);
            verify(repository).findByEmail("joao@email.com");
        }

        @Test
        @DisplayName("Deve lançar RecursoNaoEncontradoException quando não encontrado")
        void deveLancarExcecaoQuandoNaoEncontrado() {
            // Given
            when(repository.findByEmail("naoexiste@email.com")).thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> usuarioService.buscarPorEmail("naoexiste@email.com"))
                    .isInstanceOf(br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException.class)
                    .hasMessage("Usuário não encontrado");

            verify(repository).findByEmail("naoexiste@email.com");
        }
    }

    @Nested
    @DisplayName("Deletar usuário por e-mail")
    class DeletarPorEmail {

        @Test
        @DisplayName("Deve deletar usuário quando encontrado")
        void deveDeletarUsuarioQuandoEncontrado() {
            // Given
            Usuario usuario = new Usuario();
            usuario.setId(1L);
            usuario.setEmail("joao@email.com");

            when(repository.findByEmail("joao@email.com")).thenReturn(Optional.of(usuario));

            // When
            usuarioService.deletarPorEmail("joao@email.com");

            // Then
            verify(repository).delete(usuario);
        }
    }

    @Nested
    @DisplayName("Buscar usuário por ID (admin)")
    class BuscarPorId {

        @Test
        @DisplayName("Deve retornar usuário quando encontrado")
        void deveRetornarUsuarioQuandoEncontrado() {
            // Given
            Usuario usuario = new Usuario();
            usuario.setId(1L);
            usuario.setNome("João Silva");

            when(repository.findById(1L)).thenReturn(Optional.of(usuario));

            // When
            Usuario resultado = usuarioService.buscarPorId(1L);

            // Then
            assertThat(resultado).isEqualTo(usuario);
            verify(repository).findById(1L);
        }

        @Test
        @DisplayName("Deve lançar RecursoNaoEncontradoException quando não encontrado")
        void deveLancarExcecaoQuandoNaoEncontrado() {
            // Given
            when(repository.findById(999L)).thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> usuarioService.buscarPorId(999L))
                    .isInstanceOf(br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException.class)
                    .hasMessage("Usuário não encontrado: 999");

            verify(repository).findById(999L);
        }
    }

    @Nested
    @DisplayName("Deletar usuário por ID (admin)")
    class DeletarPorId {

        @Test
        @DisplayName("Deve deletar usuário quando existe")
        void deveDeletarUsuarioQuandoExiste() {
            // Given
            when(repository.existsById(1L)).thenReturn(true);

            // When
            usuarioService.deletar(1L);

            // Then
            verify(repository).deleteById(1L);
        }

        @Test
        @DisplayName("Deve lançar RecursoNaoEncontradoException quando não existe")
        void deveLancarExcecaoQuandoNaoExiste() {
            // Given
            when(repository.existsById(999L)).thenReturn(false);

            // When / Then
            assertThatThrownBy(() -> usuarioService.deletar(999L))
                    .isInstanceOf(br.com.nathan.ecommerce_tech_java.exceptions.RecursoNaoEncontradoException.class)
                    .hasMessage("Usuário não encontrado: 999");

            verify(repository).existsById(999L);
            verify(repository, never()).deleteById(anyLong());
        }
    }
}