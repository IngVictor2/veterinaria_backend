package co.edu.iub.veterinaria.dto.cliente

import co.edu.iub.veterinaria.model.TipoDocumento
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class ClienteRequest(

    @field:NotNull(message = "El tipo de documento es obligatorio")
    val tipoDocumento: TipoDocumento,

    @field:NotBlank(message = "El número de documento es obligatorio")
    @field:Size(max = 30, message = "El número de documento no puede superar 30 caracteres")
    @field:Pattern(regexp = "[A-Za-z0-9]+", message = "El documento solo admite letras y números")
    val numeroDocumento: String,

    @field:NotBlank(message = "El primer nombre es obligatorio")
    val primerNombre: String,

    val segundoNombre: String? = null,

    @field:NotBlank(message = "El primer apellido es obligatorio")
    val primerApellido: String,

    val segundoApellido: String? = null,

    @field:Pattern(regexp = "[0-9]{7,15}", message = "El teléfono debe tener entre 7 y 15 dígitos")
    val telefono: String? = null,

    @field:Email(message = "Correo inválido")
    val correo: String? = null,

    val direccion: String? = null
)
