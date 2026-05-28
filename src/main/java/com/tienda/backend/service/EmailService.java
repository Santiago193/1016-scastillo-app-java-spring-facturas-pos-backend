package com.tienda.backend.service;

import com.tienda.backend.model.Tienda;
import com.tienda.backend.repository.TiendaRepository;
import com.tienda.backend.security.TiendaContextHolder;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final TiendaRepository tiendaRepository;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.host:}")
    private String mailHost;

    /**
     * Envía un correo electrónico dinámicamente personalizado según la tienda emisora activa en el contexto.
     * Si no hay SMTP configurado, escribe el contenido completo del correo en los logs para facilitar pruebas locales.
     */
    public boolean enviarCorreoDesdeTienda(String destinatario, String asunto, String contenidoHtml) {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        
        String nombreRemitente = "Plataforma POS Multi-Tienda";
        String emailRespuesta = "notificaciones@tuplataformapos.com";

        // Si hay una tienda en el contexto activo de la sesión, personalizamos el remitente y reply-to
        if (tiendaId != null) {
            Optional<Tienda> tiendaOpt = tiendaRepository.findById(tiendaId);
            if (tiendaOpt.isPresent()) {
                Tienda tienda = tiendaOpt.get();
                nombreRemitente = tienda.getNombre();
                emailRespuesta = tienda.getEmail() != null && !tienda.getEmail().isBlank() 
                        ? tienda.getEmail() 
                        : emailRespuesta;
            }
        }

        // Si no hay servidor SMTP configurado (entorno local de desarrollo), simulamos el envío en los logs
        if (mailHost == null || mailHost.isBlank() || mailUsername == null || mailUsername.isBlank()) {
            log.info("📧 [SMTP NO CONFIGURADO - MOCK EMAIL SENT]");
            log.info("De: {} <{}>", nombreRemitente, mailUsername.isBlank() ? "notificaciones@tuplataformapos.com" : mailUsername);
            log.info("Responder a: {}", emailRespuesta);
            log.info("Para: {}", destinatario);
            log.info("Asunto: {}", asunto);
            log.info("Contenido:\n{}", contenidoHtml);
            log.info("--------------------------------------------------");
            return true;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(destinatario);
            helper.setSubject(asunto);
            helper.setText(contenidoHtml, true); // true para soportar formato HTML

            // Remitente personalizado: "Tienda X <notificaciones@tuplataformapos.com>"
            InternetAddress fromAddress = new InternetAddress(mailUsername, nombreRemitente);
            helper.setFrom(fromAddress);

            // Responder a la tienda emisora
            helper.setReplyTo(emailRespuesta);

            mailSender.send(message);
            log.info("✅ Correo enviado con éxito de parte de '{}' a {}", nombreRemitente, destinatario);
            return true;

        } catch (Exception e) {
            log.error("❌ Fallo al enviar el correo a {}: {}. Se registra en los logs como respaldo.", destinatario, e.getMessage());
            log.info("📧 [RESPALDO DE CORREO NO ENVIADO]");
            log.info("Para: {}", destinatario);
            log.info("Asunto: {}", asunto);
            log.info("Contenido HTML:\n{}", contenidoHtml);
            return false;
        }
    }
}
