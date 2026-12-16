package com.example.mastermartini.data.repository

import android.content.Context
import com.example.mastermartini.BuildConfig
import android.net.Uri
import com.example.mastermartini.data.remote.LeccionRequest
import com.example.mastermartini.data.remote.RecetaDto
import com.example.mastermartini.data.remote.RecuperarRequest
import com.example.mastermartini.data.remote.RestablecerRequest
import com.example.mastermartini.data.remote.UriRequestBody
import okhttp3.MediaType.Companion.toMediaType
import com.example.mastermartini.data.remote.NegocioDto
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import com.example.mastermartini.data.model.BusinessType
import com.example.mastermartini.data.model.Lesson
import com.example.mastermartini.data.model.Product
import com.example.mastermartini.data.model.Recipe
import com.example.mastermartini.data.model.SampleRequest
import com.example.mastermartini.data.model.User
import com.example.mastermartini.data.remote.ActualizarPerfilRequest
import com.example.mastermartini.data.remote.ApiClient
import com.example.mastermartini.data.remote.CrearPedidoRequest
import com.example.mastermartini.data.remote.InsumoDto
import com.example.mastermartini.data.remote.InsumoRequest
import com.example.mastermartini.data.remote.ItemReq
import com.example.mastermartini.data.remote.LeccionDto
import com.example.mastermartini.data.remote.LoginRequest
import com.example.mastermartini.data.remote.PedidoDto
import com.example.mastermartini.data.remote.PerfilDto
import com.example.mastermartini.data.remote.ProgresoDto
import com.example.mastermartini.data.remote.ProgresoRequest
import com.example.mastermartini.data.remote.RegistroNegocioRequest
import com.example.mastermartini.data.remote.SessionStore
import com.example.mastermartini.data.remote.VideoAccess
import com.example.mastermartini.data.remote.VideoDto


/** Qué hacer con la foto de un producto al guardarlo. */
sealed interface FotoProducto {
    object Igual : FotoProducto
    object Ninguna : FotoProducto
    data class Web(val mediaId: Long) : FotoProducto
    class Galeria(val jpeg: ByteArray) : FotoProducto
}

data class AdminOrder(val pedido: PedidoDto, val negocio: String, val datos: NegocioDto? = null)

/** 287 s → "4:47"; 3725 s → "1:02:05"; 0 → "". */
fun formatDuration(seconds: Int): String = when {
    seconds <= 0 -> ""
    seconds >= 3600 -> "%d:%02d:%02d".format(seconds / 3600, seconds % 3600 / 60, seconds % 60)
    else -> "%d:%02d".format(seconds / 60, seconds % 60)
}

class BackendRepository(
    context: Context,
    val session: SessionStore = SessionStore(context.applicationContext),
    baseUrl: String = BuildConfig.API_BASE_URL
) {
    private val appContext = context.applicationContext
    val api = ApiClient(session, baseUrl)

    init {
        VideoAccess.token = { session.token }
    }

    fun hasSavedToken(): Boolean = !session.token.isNullOrBlank()

    suspend fun login(email: String, password: String, acceso: String = "NEGOCIO"): Result<User> {
        val tokenRes = api.call { api.usuarios.login(LoginRequest(email.trim(), password, acceso)) }
            .getOrElse { return Result.failure(it) }
        session.save(tokenRes)
        return loadCurrentUser()
    }

    suspend fun registerBusiness(user: User, password: String): Result<User> {
        val req = RegistroNegocioRequest(
            nombreNegocio = user.businessName,
            rut = user.businessRut,
            rubro = user.businessType.name,
            direccion = user.address,
            telefono = user.phone,
            numEmpleados = user.employeeCount,
            nombreAdmin = user.name,
            email = user.email,
            password = password
        )
        val tokenRes = api.call { api.usuarios.registrarNegocio(req) }
            .getOrElse { return Result.failure(it) }
        session.save(tokenRes)
        return loadCurrentUser()
    }

    suspend fun renewSession(): Result<User> {
        if (!hasSavedToken()) return Result.failure(Exception("Sin sesión"))
        val tokenRes = api.call { api.usuarios.renovar() }
            .getOrElse {
                session.clear()
                return Result.failure(it)
            }
        session.save(tokenRes)
        return loadCurrentUser()
    }

    suspend fun loadCurrentUser(): Result<User> {
        val perfil = api.call { api.usuarios.obtenerPerfil() }
            .getOrElse { return Result.failure(it) }
        val progreso = api.call { api.catalogo.listarProgreso() }.getOrDefault(emptyList())
        return Result.success(perfil.toUser(progreso))
    }

    suspend fun updateProfile(user: User, previous: User): Result<User> {
        val esAdmin = user.businessId != null
        val req = ActualizarPerfilRequest(
            nombre = user.name.takeIf { it != previous.name },
            lecturaAumentada = user.largeTextEnabled.takeIf { it != previous.largeTextEnabled },
            direccion = if (esAdmin && user.address != previous.address) user.address else null,
            telefono = if (esAdmin && user.phone != previous.phone) user.phone else null,
            numEmpleados = if (esAdmin && user.employeeCount != previous.employeeCount) user.employeeCount else null
        )
        val perfil = api.call { api.usuarios.actualizarPerfil(req) }
            .getOrElse { return Result.failure(it) }
        val progreso = api.call { api.catalogo.listarProgreso() }.getOrDefault(emptyList())
        return Result.success(perfil.toUser(progreso))
    }

    suspend fun loadProducts(): Result<List<Product>> =
        api.call { api.catalogo.listarInsumos().map { it.toProduct() } }

    // Si la lista de videos falla, las lecciones se ven igual (sin video) en vez de no cargar nada.
    private suspend fun loadVideos(): Map<Long, VideoDto> =
        api.call { api.videos.listarVideos() }.getOrDefault(emptyList()).associateBy { it.leccionId }

    suspend fun loadLessons(): Result<List<Lesson>> {
        val videos = loadVideos()
        return api.call { api.catalogo.listarLecciones().map { it.toLesson(videos[it.id]) } }
    }

    suspend fun loadLessonDetail(lessonId: Long): Result<Lesson> {
        val video = loadVideos()[lessonId]
        return api.call { api.catalogo.obtenerLeccion(lessonId).toLesson(video) }
    }

    suspend fun updateProgress(lessonId: Long, guardada: Boolean? = null, completada: Boolean? = null): Result<ProgresoDto> =
        api.call { api.catalogo.actualizarProgreso(lessonId, ProgresoRequest(guardada, completada)) }

    suspend fun loadSampleRequests(user: User): Result<List<SampleRequest>> {
        return api.call { api.pedidos.listarPedidos().flatMap { it.toSampleRequests(user) } }
    }

    suspend fun createSampleRequest(items: List<Pair<Long, Int>>, address: String, notes: String, metodoPago: String? = null): Result<PedidoDto> {
        val req = CrearPedidoRequest(
            items = items.map { (id, qty) -> ItemReq(id, qty) },
            notas = notes.trim().ifBlank { null },
            direccionEnvio = address.trim(),
            metodoPago = metodoPago
        )
        return api.call { api.pedidos.crearPedido(req) }
    }

    // ---- Administrador (Master Martini) ----

    suspend fun adminLogin(email: String, password: String): Result<User> {
        val user = login(email, password, acceso = "MASTER_MARTINI").getOrElse { return Result.failure(it) }
        if (user.role != "ADMIN") {
            session.clear()
            return Result.failure(Exception("Esta cuenta no es de Master Martini."))
        }
        return Result.success(user)
    }

    suspend fun loadAllOrders(): Result<List<AdminOrder>> {
        val nombres = api.call { api.usuarios.listarNegocios() }.getOrDefault(emptyList()).associateBy { it.id }
        return api.call { api.pedidos.listarPedidos().map { AdminOrder(it, nombres[it.negocioId]?.nombre ?: "Negocio ${it.negocioId}", nombres[it.negocioId]) } }
    }

    suspend fun loadBusinesses(): Result<List<NegocioDto>> = api.call { api.usuarios.listarNegocios() }

    suspend fun verifyBusiness(id: Long): Result<NegocioDto> = api.call { api.usuarios.verificarNegocio(id) }

    suspend fun rejectBusiness(id: Long): Result<NegocioDto> = api.call { api.usuarios.rechazarNegocio(id) }

    suspend fun rejectOrder(id: Long): Result<PedidoDto> = api.call { api.pedidos.rechazarPedido(id) }

    suspend fun changeOrder(id: Long, estado: String): Result<PedidoDto> = api.call { api.pedidos.cambiarEstadoPedido(id, estado) }

    /** Crea la lección y luego su receta; si la receta falla, la lección no queda a medias. */
    suspend fun createLesson(req: LeccionRequest, receta: RecetaDto?): Result<Long> {
        val leccion = api.call { api.catalogo.crearLeccion(req) }.getOrElse { return Result.failure(it) }
        if (receta != null) {
            api.call { api.catalogo.guardarReceta(leccion.id, receta) }.onFailure {
                discardLesson(leccion.id)
                return Result.failure(it)
            }
        }
        return Result.success(leccion.id)
    }

    suspend fun updateLesson(id: Long, req: LeccionRequest, receta: RecetaDto?): Result<Unit> = api.call {
        api.catalogo.actualizarLeccion(id, req)
        if (receta != null) api.catalogo.guardarReceta(id, receta)
    }

    suspend fun uploadVideo(leccionId: Long, uri: Uri, thumbnail: ByteArray?, onProgress: (Float) -> Unit): Result<VideoDto> {
        val resolver = appContext.contentResolver
        val body = UriRequestBody(resolver, uri, "video/mp4".toMediaType()) { sent, total ->
            if (total > 0) onProgress(sent.toFloat() / total)
        }
        val video = MultipartBody.Part.createFormData("video", "video.mp4", body)
        val mini = thumbnail?.let { MultipartBody.Part.createFormData("miniatura", "miniatura.jpg", it.toRequestBody("image/jpeg".toMediaType())) }
        val id = leccionId.toString().toRequestBody("text/plain".toMediaType())
        return api.call { api.videos.subirVideo(id, video, mini) }
    }

    suspend fun discardLesson(leccionId: Long): Result<Unit> = api.call {
        val r = api.catalogo.borrarLeccion(leccionId)
        if (!r.isSuccessful) throw HttpException(r)
    }

    /** Borra la lección (y antes su video propio, si lo tiene). Si el video ya no existe (404) sigue igual. */
    suspend fun deleteLesson(leccionId: Long, hasVideo: Boolean): Result<Unit> {
        if (hasVideo) {
            api.call {
                val r = api.videos.borrarVideo(leccionId)
                if (!r.isSuccessful && r.code() != 404) throw HttpException(r)
            }.onFailure { return Result.failure(it) }
        }
        return discardLesson(leccionId)
    }

    /** Crea un producto (insumo) en el catálogo; el servidor rechaza con 409 si el nombre ya existe. */
    suspend fun createProduct(name: String, description: String, mediaId: Long? = null): Result<Product> =
        api.call { api.catalogo.crearInsumo(InsumoRequest(name.trim(), description.trim(), imagenMediaId = mediaId)).toProduct() }

    suspend fun uploadProductPhoto(insumoId: Long, jpeg: ByteArray): Result<Unit> = api.call {
        api.catalogo.subirImagenInsumo(insumoId, jpeg.toRequestBody("image/jpeg".toMediaType()))
        Unit
    }

    /** El PUT del catálogo reemplaza también la imagen, así que se relee antes para no borrarla. */
    suspend fun updateProduct(insumoId: Long, name: String, description: String, foto: FotoProducto = FotoProducto.Igual): Result<Unit> = api.call {
        val actual = api.catalogo.obtenerInsumo(insumoId)
        val (recurso, mediaId) = when (foto) {
            is FotoProducto.Web -> null to foto.mediaId
            FotoProducto.Ninguna -> null to null
            else -> actual.imagenRecurso to actual.imagenMediaId
        }
        api.catalogo.actualizarInsumo(insumoId, InsumoRequest(name.trim(), description.trim(), recurso, mediaId))
        if (foto is FotoProducto.Galeria) api.catalogo.subirImagenInsumo(insumoId, foto.jpeg.toRequestBody("image/jpeg".toMediaType()))
    }

    /** El servidor no lo borra de la base: lo marca inactivo y deja de aparecer en el catálogo y en las lecciones. */
    suspend fun deleteProduct(insumoId: Long): Result<Unit> = api.call {
        val r = api.catalogo.borrarInsumo(insumoId)
        if (!r.isSuccessful) throw HttpException(r)
    }

    suspend fun requestPasswordReset(email: String): Result<Unit> = api.call {
        api.usuarios.recuperar(RecuperarRequest(email.trim()))
        Unit
    }

    suspend fun resetPassword(email: String, code: String, newPassword: String): Result<Unit> = api.call {
        val r = api.usuarios.restablecer(RestablecerRequest(email.trim(), code.trim(), newPassword))
        if (!r.isSuccessful) throw HttpException(r)
    }

    fun logout() {
        session.clear()
    }

    private fun drawableByName(name: String?): Int? {
        if (name.isNullOrBlank()) return null
        return appContext.resources.getIdentifier(name, "drawable", appContext.packageName).takeIf { it != 0 }
    }

    private fun InsumoDto.toProduct() = Product(
        id = clave,
        name = nombre,
        description = descripcion,
        imageRes = drawableByName(imagenRecurso),
        imageUrl = when {
            imagenRecurso?.startsWith("subida_") == true -> "${BuildConfig.API_BASE_URL}catalogo/insumos/$id/imagen?v=$imagenRecurso"
            drawableByName(imagenRecurso) == null && imagenMediaId != null -> "mm-media:$imagenMediaId"
            else -> null
        },
        backendId = id
    )

    private fun LeccionDto.toLesson(video: VideoDto?) = Lesson(
        id = id.toString(),
        title = titulo,
        description = descripcion,
        category = categoria,
        chefName = chef,
        durationSeconds = video?.duracionSeg ?: 0,
        durationFormatted = formatDuration(video?.duracionSeg ?: 0),
        difficulty = dificultad,
        recommendedFor = recomendadoPara.map { BusinessType.fromBackend(it) },
        productsUsed = insumos.map { it.toProduct() },
        recipe = receta?.let { Recipe(it.ingredientes, it.pasos) },
        backendId = id,
        hasRecipe = tieneReceta,
        hasVideo = video != null,
        hasThumbnail = video?.tieneMiniatura == true
    )

    private fun PerfilDto.toUser(progreso: List<ProgresoDto>) = User(
        id = id.toString(),
        name = nombre,
        email = email,
        phone = negocio?.telefono.orEmpty(),
        businessName = negocio?.nombre ?: "Master Martini",
        businessRut = negocio?.rut.orEmpty(),
        address = negocio?.direccion.orEmpty(),
        businessType = negocio?.rubro?.let { BusinessType.fromBackend(it) } ?: BusinessType.PANADERIA_PASTELERIA,
        employeeCount = negocio?.numEmpleados ?: 1,
        interests = emptyList(),
        favoriteLessonIds = progreso.filter { it.guardada }.map { it.leccionId.toString() }.toSet(),
        completedLessonIds = progreso.filter { it.completada }.map { it.leccionId.toString() }.toSet(),
        largeTextEnabled = lecturaAumentada,
        role = rol,
        businessId = negocio?.id,
        verified = negocio?.verificado ?: true
    )

    private fun PedidoDto.toSampleRequests(user: User): List<SampleRequest> {
        val estadoLegible = when (estado) {
            "DESPACHADO" -> "En tránsito"
            "ENTREGADO" -> "Entregada"
            "APROBADO" -> "En preparación"
            "RECHAZADO" -> "Rechazada"
            "CANCELADO" -> "Cancelada"
            else -> "Pendiente"
        }
        val fecha = creadoEn.take(10)
        return items.map { item ->
            SampleRequest(
                id = "${id}_${item.insumoId}",
                userId = usuarioId.toString(),
                userEmail = user.email,
                productId = item.insumoId.toString(),
                productName = item.insumoNombre,
                businessName = user.businessName,
                contactPhone = user.phone,
                deliveryAddress = direccionEnvio,
                requestedAt = fecha,
                status = estadoLegible,
                notes = notas,
                quantity = item.cantidad
            )
        }
    }
}