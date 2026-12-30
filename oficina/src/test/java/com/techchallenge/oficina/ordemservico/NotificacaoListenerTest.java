package com.techchallenge.oficina.ordemservico;

import com.techchallenge.oficina.clientes.entidades.Cliente;
import com.techchallenge.oficina.ordemservico.dominio.eventos.StatusOSAlteradoEvent;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.entidades.StatusOS;
import com.techchallenge.oficina.ordemservico.notificacao.EmailStatusOS;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificacaoListenerTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private EmailStatusOS emailStatusOS;

    private final MimeMessage mensagem = new MimeMessage((Session) null);
    private final OrdemServico os = new OrdemServico(StatusOS.EM_EXECUCAO, null,
            new Cliente("Maria", "Silva", "maria@email.com", "52998224725", null), null);
    private NotificacaoListener listener;

    @BeforeEach
    void configurar() {
        listener = new NotificacaoListener(mailSender, emailStatusOS, "oficina@example.com");
        when(mailSender.createMimeMessage()).thenReturn(mensagem);
        when(emailStatusOS.assunto(os)).thenReturn("Assunto do e-mail");
        when(emailStatusOS.corpo(os)).thenReturn("<p>Corpo do e-mail</p>");
    }

    @Test
    @DisplayName("Envia o e-mail para o cliente dono da OS")
    void deveEnviarEmailAoCliente() throws Exception {
        listener.notificarMudancaDeStatus(new StatusOSAlteradoEvent(os));

        verify(mailSender).send(mensagem);
        assertThat(mensagem.getRecipients(Message.RecipientType.TO)).extracting(Object::toString)
                .containsExactly("maria@email.com");
        assertThat(mensagem.getFrom()).extracting(Object::toString).containsExactly("oficina@example.com");
        assertThat(mensagem.getSubject()).isEqualTo("Assunto do e-mail");
        assertThat(mensagem.getContent()).isEqualTo("<p>Corpo do e-mail</p>");
    }

    @Test
    @DisplayName("Falha no servidor de e-mail não propaga o erro")
    void falhaNoEnvioNaoDevePropagar() {
        doThrow(new MailSendException("servidor fora do ar")).when(mailSender).send(mensagem);

        assertThatCode(() -> listener.notificarMudancaDeStatus(new StatusOSAlteradoEvent(os)))
                .doesNotThrowAnyException();
    }
}
