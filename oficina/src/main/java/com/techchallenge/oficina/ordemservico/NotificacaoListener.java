package com.techchallenge.oficina.ordemservico;

import com.techchallenge.oficina.ordemservico.dominio.eventos.StatusOSAlteradoEvent;
import com.techchallenge.oficina.ordemservico.entidades.OrdemServico;
import com.techchallenge.oficina.ordemservico.notificacao.EmailStatusOS;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.nio.charset.StandardCharsets;

/** Avisa o cliente por e-mail quando o status da OS muda. */
@Component
public class NotificacaoListener {

    private static final Logger LOG = LoggerFactory.getLogger(NotificacaoListener.class);

    private final JavaMailSender mailSender;
    private final EmailStatusOS emailStatusOS;
    private final String remetente;

    public NotificacaoListener(JavaMailSender mailSender, EmailStatusOS emailStatusOS,
                               @Value("${oficina.email-remetente}") String remetente) {
        this.mailSender = mailSender;
        this.emailStatusOS = emailStatusOS;
        this.remetente = remetente;
    }

    /**
     * Roda depois do commit, para nunca avisar uma mudança que foi desfeita, e em outra thread, para uma falha
     * ou demora do servidor de e-mail não afetar a operação na OS.
     */
    @Async
    @TransactionalEventListener
    public void notificarMudancaDeStatus(StatusOSAlteradoEvent evento) {
        OrdemServico os = evento.ordemServico();
        try {
            mailSender.send(montarMensagem(os));
            LOG.info("E-mail de mudança de status da OS {} enviado: {}", os.getId(), os.getStatus());
        } catch (MessagingException | MailException e) {
            LOG.error("Falha ao enviar o e-mail de mudança de status da OS {}: {}", os.getId(), os.getStatus(), e);
        }
    }

    private MimeMessage montarMensagem(OrdemServico os) throws MessagingException {
        MimeMessage mensagem = mailSender.createMimeMessage();
        MimeMessageHelper email = new MimeMessageHelper(mensagem, StandardCharsets.UTF_8.name());
        email.setFrom(remetente);
        email.setTo(os.getCliente().getEmail());
        email.setSubject(emailStatusOS.assunto(os));
        email.setText(emailStatusOS.corpo(os), true);
        return mensagem;
    }
}
