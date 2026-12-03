package com.example.mastermartini.data.remote

// --- Errores ---
data class ApiErrorResponse(val codigo: String, val mensaje: String)

// --- Usuarios / Auth ---
data class RegistroNegocioRequest(
    val nombreNegocio: String,
    val rut: String,
    val rubro: String,
    val direccion: String,
    val telefono: String,
    val numEmpleados: Int,
    val nombreAdmin: String,
    val email: String,
    val password: String
)

data class LoginRequest(val email: String, val password: String, val acceso: String)
data class RecuperarRequest(val email: String)
data class RecuperarResponse(val codigoDemo: String?)
data class RestablecerRequest(val email: String, val codigo: String, val nuevaPassword: String)

data class TokenResponse(
    val token: String,
    val rol: String,
    val negocioId: Long?,
    val verificado: Boolean,
    val nombre: String
)

data class NegocioDto(
    val id: Long,
    val nombre: String,
    val rut: String,
    val rubro: String,
    val direccion: String,
    val telefono: String,
    val numEmpleados: Int,
    val verificado: Boolean
)

data class PerfilDto(
    val id: Long,
    val nombre: String,
    val email: String,
    val rol: String,
    val lecturaAumentada: Boolean,
    val negocio: NegocioDto?
)

data class ActualizarPerfilRequest(
    val nombre: String? = null,
    val lecturaAumentada: Boolean? = null,
    val direccion: String? = null,
    val telefono: String? = null,
    val numEmpleados: Int? = null
)

data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val email: String,
    val rol: String,
    val activo: Boolean
)

data class CrearMiembroRequest(val nombre: String, val email: String, val password: String, val rol: String)
data class ActualizarMiembroRequest(val nombre: String? = null, val rol: String? = null)
data class CrearComercialRequest(val nombre: String, val email: String, val password: String)

// --- Catálogo ---
data class InsumoDto(
    val id: Long,
    val clave: String,
    val nombre: String,
    val descripcion: String,
    val imagenRecurso: String?,
    val imagenMediaId: Long?
)

data class InsumoRequest(
    val nombre: String,
    val descripcion: String,
    val imagenRecurso: String? = null,
    val imagenMediaId: Long? = null
)

data class RecetaDto(val ingredientes: List<String>, val pasos: List<String>)

data class LeccionDto(
    val id: Long,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val chef: String,
    val youtubeId: String,
    val dificultad: String,
    val recomendadoPara: List<String>,
    val insumos: List<InsumoDto>,
    val tieneReceta: Boolean,
    val receta: RecetaDto?
)

data class LeccionRequest(
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val chef: String,
    val youtubeId: String,
    val dificultad: String,
    val recomendadoPara: List<String>,
    val insumoIds: List<Long>
)

data class ProgresoDto(val leccionId: Long, val guardada: Boolean, val completada: Boolean)
data class ProgresoRequest(val guardada: Boolean? = null, val completada: Boolean? = null)

// --- Pedidos ---
data class ItemReq(val insumoId: Long, val cantidad: Int)
data class CrearPedidoRequest(val items: List<ItemReq>, val notas: String? = null, val direccionEnvio: String)
data class LimiteDto(val maxUnidadesMes: Int)

data class ItemDto(val insumoId: Long, val insumoNombre: String, val cantidad: Int)
data class PedidoDto(
    val id: Long,
    val negocioId: Long,
    val usuarioId: Long,
    val estado: String,
    val notas: String,
    val direccionEnvio: String,
    val creadoEn: String,
    val actualizadoEn: String,
    val items: List<ItemDto>
)