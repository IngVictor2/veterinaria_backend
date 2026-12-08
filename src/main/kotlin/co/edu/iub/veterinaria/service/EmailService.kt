package co.edu.iub.veterinaria.service

import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.mail.internet.MimeMessage
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.stereotype.Service
import org.springframework.web.util.HtmlUtils
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

@Service
class EmailService(
    private val mailSenderProvider: ObjectProvider<JavaMailSender>,
    private val objectMapper: ObjectMapper,
    @Value("\${app.mail-provider:smtp}") private val mailProvider: String,
    @Value("\${app.mail-api-key:}") private val mailApiKey: String,
    @Value("\${app.mail-api-url:}") private val mailApiUrl: String,
    @Value("\${spring.mail.host:}") private val mailHost: String,
    @Value("\${app.frontend-url}") private val frontendUrl: String,
    @Value("\${app.mail-from}") private val mailFrom: String,
    @Value("\${app.mail-from-name:VetClinic}") private val mailFromName: String,
    @Value("\${app.mail-enabled:true}") private val mailEnabled: Boolean,
    @Value("\${app.mail-log-link:false}") private val logLink: Boolean
) {

    private val log = LoggerFactory.getLogger(EmailService::class.java)

    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build()

    fun enviarRecuperacionPassword(correo: String, nombre: String, token: String) {
        val enlace = "${frontendUrl.trimEnd('/')}/reset-password?token=$token"
        val enlaceApp = "vetclinic://reset-password?token=$token"

        if (!mailEnabled) {
            log.warn("El envío de correos está deshabilitado. No se envió el correo a {}", correo)
            return
        }

        val tema = "Recupera tu contraseña | VetClinic"
        val html = construirHtml(nombre, enlace, enlaceApp)
        val provider = mailProvider.trim().lowercase()

        when (provider) {
            "brevo", "sendgrid" -> enviarPorApi(provider, correo, tema, html)
            else -> enviarPorSmtp(correo, tema, html, enlace)
        }
    }

    private fun enviarPorApi(provider: String, correo: String, tema: String, html: String) {
        if (mailApiKey.isBlank()) {
            log.warn("MAIL_API_KEY no está configurada. No se envió el correo a {}", correo)
            return
        }

        val url = mailApiUrl.ifBlank {
            if (provider == "brevo") {
                "https://api.brevo.com/v3/smtp/email"
            } else {
                "https://api.sendgrid.com/v3/mail/send"
            }
        }

        val payload: Map<String, Any> = if (provider == "brevo") {
            mapOf(
                "sender" to mapOf("name" to mailFromName, "email" to mailFrom),
                "to" to listOf(mapOf("email" to correo)),
                "subject" to tema,
                "htmlContent" to html
            )
        } else {
            mapOf(
                "personalizations" to listOf(
                    mapOf("to" to listOf(mapOf("email" to correo)))
                ),
                "from" to mapOf("email" to mailFrom, "name" to mailFromName),
                "subject" to tema,
                "content" to listOf(mapOf("type" to "text/html", "value" to html))
            )
        }

        val requestBuilder = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(15))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))

        if (provider == "brevo") {
            requestBuilder.header("api-key", mailApiKey)
        } else {
            requestBuilder.header("Authorization", "Bearer $mailApiKey")
        }

        val response = httpClient.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) {
            throw IllegalStateException(
                "El proveedor $provider rechazó el correo (${response.statusCode()}): ${response.body()}"
            )
        }
        log.info("Correo de recuperación enviado por {} a {}", provider, correo)
    }

    private fun enviarPorSmtp(correo: String, tema: String, html: String, enlace: String) {
        if (mailHost.isBlank()) {
            if (logLink) {
                log.warn("SMTP no configurado. Enlace de recuperación para {}: {}", correo, enlace)
            } else {
                log.warn("SMTP no configurado. No se envió el correo de recuperación a {}", correo)
            }
            return
        }

        val mailSender = mailSenderProvider.getIfAvailable()
        if (mailSender == null) {
            log.warn("No hay JavaMailSender disponible. No se envió el correo a {}", correo)
            return
        }

        val message: MimeMessage = mailSender.createMimeMessage()
        val helper = MimeMessageHelper(message, true, "UTF-8")
        helper.setFrom(mailFrom)
        helper.setTo(correo)
        helper.setSubject(tema)
        helper.setText(html, true)
        mailSender.send(message)
        log.info("Correo de recuperación enviado por SMTP a {}", correo)
    }

    private fun construirHtml(nombre: String, enlace: String, enlaceApp: String): String {
        val nombreSeguro = HtmlUtils.htmlEscape(nombre)
        val enlaceSeguro = HtmlUtils.htmlEscape(enlace)
        val enlaceAppSeguro = HtmlUtils.htmlEscape(enlaceApp)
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
              <p style="margin: 0 0 28px;">
                <a href="$enlaceAppSeguro"
                   style="background: #ffffff; color: #9D343C; padding: 11px 20px; border-radius: 8px; text-decoration: none; font-weight: bold; border: 1px solid #9D343C;">
                  Abrir en la app
                </a>
              </p>
              <p style="font-size: 12px; color: #6b7280;">Si tienes la app instalada, este bot&oacute;n la abrir&aacute; directamente. En un computador o sin la app, usa el bot&oacute;n principal.</p>
              <p>El enlace vence en 1 hora y solo puede usarse una vez.</p>
              <p>Si no solicitaste este cambio, ignora este mensaje; tu contraseña actual sigue funcionando.</p>
              <p style="font-size: 12px; color: #6b7280;">VetClinic · Clínica veterinaria</p>
            </div>
        """.trimIndent()
    }
}
