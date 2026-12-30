package com.techchallenge.oficina.funcionario.consultar;

import com.techchallenge.oficina.funcionario.dominio.CadastraFuncionarioRequest;
import com.techchallenge.oficina.funcionario.dominio.FuncionarioRepository;
import com.techchallenge.oficina.funcionario.dominio.FuncionarioResponse;
import com.techchallenge.oficina.funcionario.entidades.Funcionario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FuncionarioServiceTest {

    @Mock
    private FuncionarioRepository repository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void deveCadastrarFuncionarioComSenhaCriptografadaEmBCrypt() {
        FuncionarioService service = new FuncionarioService(repository, passwordEncoder);
        CadastraFuncionarioRequest request = new CadastraFuncionarioRequest("João Silva", "joao@empresa.com", "Senha@123");
        when(repository.save(any(Funcionario.class))).thenAnswer(inv -> inv.getArgument(0));

        FuncionarioResponse response = service.cadastrarFuncionario(request);

        ArgumentCaptor<Funcionario> captor = ArgumentCaptor.forClass(Funcionario.class);
        verify(repository).save(captor.capture());

        Funcionario salvo = captor.getValue();
        assertThat(salvo.getNome()).isEqualTo("João Silva");
        assertThat(salvo.getEmail()).isEqualTo("joao@empresa.com");
        assertThat(salvo.getSenhaHash()).isNotEqualTo("Senha@123");
        assertThat(passwordEncoder.matches("Senha@123", salvo.getSenhaHash())).isTrue();
        assertThat(salvo.getAdmin()).isFalse();
        assertThat(salvo.getAtivo()).isTrue();
        assertThat(response.nome()).isEqualTo("João Silva");
        assertThat(response.email()).isEqualTo("joao@empresa.com");
    }

    @Test
    void deveConsultarFuncionarios() {
        FuncionarioService service = new FuncionarioService(repository, passwordEncoder);
        Funcionario funcionario = new Funcionario("Ana Silva", "ana@empresa.com", "$2a$10$hash", false, true);
        when(repository.findAll()).thenReturn(List.of(funcionario));

        List<FuncionarioResponse> response = service.consultarFuncionarios();

        assertThat(response).hasSize(1);
        assertThat(response.getFirst().nome()).isEqualTo("Ana Silva");
        assertThat(response.getFirst().email()).isEqualTo("ana@empresa.com");
    }
}
