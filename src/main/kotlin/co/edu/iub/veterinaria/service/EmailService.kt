package co.edu.iub.veterinaria.service

import jakarta.mail.internet.MimeMessage
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.stereotype.Service
import org.springframework.web.util.HtmlUtils

@Service
class EmailService(
    private val mailSenderProvider: ObjectProvider<JavaMailSender>,
    @Value("\${spring.mail.host:}") private val mailHost: String,
    @Value("\${app.frontend-url}") private val frontendUrl: String,
    @Value("\${app.mail-from}") private val mailFrom: String,
    @Value("\${app.mail-enabled:true}") private val mailEnabled: Boolean,
    @Value("\${app.mail-log-link:false}") private val logLink: Boolean
) {

    private val log = LoggerFactory.getLogger(EmailService::class.java)

    fun enviarRecuperacionPassword(correo: String, nombre: String, token: String) {
        val enlace = "${frontendUrl.trimEnd('/')}/reset-password?token=$token"

        if (!mailEnabled || mailHost.isBlank()) {
            if (logLink) {
                log.warn("SMTP no configurado. Enlace de recuperación para {}: {}", correo, enlace)
            } else {
                log.warn("SMTP no configurado. No se envió el correo de recuperación a {}", correo)
            }
            return
        }

        val mailSender = mailSenderProvider.getIfAvailable()
        if (mailSender == null) {
            log.warn("No hay JavaMailSender disponible. No se envió el correo de recuperación a {}", correo)
            return
        }

        val message: MimeMessage = mailSender.createMimeMessage()
        val helper = MimeMessageHelper(message, true, "UTF-8")
        helper.setFrom(mailFrom)
        helper.setTo(correo)
        helper.setSubject("Recupera tu contraseña | VetClinic")
        helper.setText(construirHtml(nombre, enlace), true)
        mailSender.send(message)
        log.info("Correo de recuperación enviado a {}", correo)
    }

    private fun construirHtml(nombre: String, enlace: String): String {
        val nombreSeguro = HtmlUtils.htmlEscape(nombre)
        val enlaceSeguro = HtmlUtils.htmlEscape(enlace)
        return """
            <div style="font-family: Arial, sans-serif; color: #374151; max-width: 560px; margin: 0 auto;">
              <h2 style="color: #9D343C;">Recupera tu contraseña</h2>
              <p>Hola, $nombreSeguro.</p>
              <p>Recibimos una solicitud para restablecer la contraseña de tu cuenta en VetClinic.</p>
              <p style="margin: 28px 0;">
                <a href="$enlaceSeguro"
                   style="background: #9D343C; color: #ffffff; padding: 12px 20px; border-radius: 8px; text-decoration: none; font-weight: bold;">
                  Restablecer contraseña
                </a>
              </p>
              <p>El enlace vence en 1 hora y solo puede usarse una vez.</p>
              <p>Si no solicitaste este cambio, ignora este mensaje; tu contraseña actual sigue funcionando.</p>
              <p style="font-size: 12px; color: #6b7280;">VetClinic · Clínica veterinaria</p>
            </div>
        """.trimIndent()
    }
}
