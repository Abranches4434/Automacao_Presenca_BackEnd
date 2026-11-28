package com.automacao.backend.application.infrastructure.email;

import com.automacao.backend.config.SecurityProperties;
import com.automacao.backend.domain.Usuario;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Envio do e-mail de redefinição de senha (§4.6, F9). Usa o {@link JavaMailSender} quando há servidor configurado
 * ({@code SPRING_MAIL_HOST}). Sem servidor: no profile dev o link vai para o log (para testar o fluxo localmente);
 * nos demais profiles apenas um aviso é registrado — o token nunca é logado fora do dev (§4.5).
 * Falhas de envio são registradas e não propagadas, para não revelar se o e-mail existe.
 */
@Slf4j
@Service
public class EmailService {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final SecurityProperties securityProperties;
    private final Environment environment;

    public EmailService(ObjectProvider<JavaMailSender> mailSender, SecurityProperties securityProperties, Environment environment) {
        this.mailSender = mailSender;
        this.securityProperties = securityProperties;
        this.environment = environment;
    }

    public void enviarRedefinicaoSenha(Usuario usuario, String token) {
        var config = securityProperties.getRedefinicaoSenha();
        String link = config.getUrlBase() + token;

        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            if (environment.acceptsProfiles(Profiles.of("dev"))) {
                log.info("[dev] E-mail não configurado. Link de redefinição para {}: {}", usuario.getEmail(), link);
            } else {
                log.warn("E-mail não configurado (SPRING_MAIL_HOST): a redefinição de senha do usuário {} não foi enviada.", usuario.getId());
            }
            return;
        }

        SimpleMailMessage mensagem = new SimpleMailMessage();
        mensagem.setFrom(config.getRemetente());
        mensagem.setTo(usuario.getEmail());
        mensagem.setSubject("Redefinição de senha");
        mensagem.setText(String.format("""
            Olá, %s.

            Recebemos um pedido para redefinir a sua senha. Para criar uma nova senha, acesse o link abaixo
            (válido por %d minutos e de uso único):

            %s

            Se você não fez este pedido, ignore esta mensagem — sua senha continua a mesma.
            """, usuario.getNome(), config.getValidadeMinutos(), link));
        try {
            sender.send(mensagem);
        } catch (MailException ex) {
            log.error("Falha ao enviar e-mail de redefinição de senha para o usuário {}", usuario.getId(), ex);
        }
    }
}
