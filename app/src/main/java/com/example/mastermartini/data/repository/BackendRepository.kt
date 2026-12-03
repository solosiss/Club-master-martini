package com.example.mastermartini.data.repository

import android.content.Context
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
import com.example.mastermartini.data.remote.ItemReq
import com.example.mastermartini.data.remote.LeccionDto
import com.example.mastermartini.data.remote.LoginRequest
import com.example.mastermartini.data.remote.PedidoDto
import com.example.mastermartini.data.remote.PerfilDto
import com.example.mastermartini.data.remote.ProgresoDto
import com.example.mastermartini.data.remote.ProgresoRequest
import com.example.mastermartini.data.remote.RegistroNegocioRequest
import com.example.mastermartini.data.remote.SessionStore

class BackendRepository(context: Context) {
    private val appContext = context.applicationContext
    val session = SessionStore(appContext)
    val api = ApiClient(session)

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
        val esAdmin = user.role == "ADMIN"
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

    suspend fun loadLessons(): Result<List<Lesson>> =
        api.call { api.catalogo.listarLecciones().map { it.toLesson() } }

    suspend fun loadLessonDetail(lessonId: Long): Result<Lesson> =
        api.call { api.catalogo.obtenerLeccion(lessonId).toLesson() }

    suspend fun updateProgress(lessonId: Long, guardada: Boolean? = null, completada: Boolean? = null): Result<ProgresoDto> =
        api.call { api.catalogo.actualizarProgreso(lessonId, ProgresoRequest(guardada, completada)) }

    suspend fun loadSampleRequests(user: User): Result<List<SampleRequest>> {
        if (user.role == "EMPLEADO") return Result.success(emptyList())
        return api.call { api.pedidos.listarPedidos().flatMap { it.toSampleRequests(user) } }
    }

    suspend fun createSampleRequest(items: List<Pair<Long, Int>>, address: String, notes: String): Result<PedidoDto> {
        val req = CrearPedidoRequest(
            items = items.map { (id, qty) -> ItemReq(id, qty) },
            notas = notes.trim().ifBlank { null },
            direccionEnvio = address.trim()
        )
        return api.call { api.pedidos.crearPedido(req) }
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
        imageUrl = null,
        backendId = id
    )

    private fun LeccionDto.toLesson() = Lesson(
        id = id.toString(),
        title = titulo,
        description = descripcion,
        category = categoria,
        chefName = chef,
        durationSeconds = 0,
        durationFormatted = "",
        youtubeVideoId = youtubeId,
        difficulty = dificultad,
        recommendedFor = recomendadoPara.map { BusinessType.fromBackend(it) },
        productsUsed = insumos.map { it.toProduct() },
        recipe = receta?.let { Recipe(it.ingredientes, it.pasos) },
        backendId = id,
        hasRecipe = tieneReceta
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
            "DESPACHADO" -> "Despachada"
            "APROBADO" -> "Aprobada"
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