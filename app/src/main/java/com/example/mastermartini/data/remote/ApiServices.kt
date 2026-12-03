package com.example.mastermartini.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface UsuariosApi {
    @POST("usuarios/auth/registro-negocio")
    suspend fun registrarNegocio(@Body req: RegistroNegocioRequest): TokenResponse

    @POST("usuarios/auth/login")
    suspend fun login(@Body req: LoginRequest): TokenResponse

    @POST("usuarios/auth/renovar")
    suspend fun renovar(): TokenResponse

    @POST("usuarios/auth/recuperar")
    suspend fun recuperar(@Body req: RecuperarRequest): RecuperarResponse

    @POST("usuarios/auth/restablecer")
    suspend fun restablecer(@Body req: RestablecerRequest): Response<Unit>

    @GET("usuarios/perfil")
    suspend fun obtenerPerfil(): PerfilDto

    @PUT("usuarios/perfil")
    suspend fun actualizarPerfil(@Body req: ActualizarPerfilRequest): PerfilDto

    @GET("usuarios/equipo")
    suspend fun listarEquipo(): List<UsuarioDto>

    @POST("usuarios/equipo")
    suspend fun crearMiembro(@Body req: CrearMiembroRequest): UsuarioDto

    @PUT("usuarios/equipo/{id}")
    suspend fun actualizarMiembro(@Path("id") id: Long, @Body req: ActualizarMiembroRequest): UsuarioDto

    @DELETE("usuarios/equipo/{id}")
    suspend fun borrarMiembro(@Path("id") id: Long): Response<Unit>

    @GET("usuarios/negocios")
    suspend fun listarNegocios(): List<NegocioDto>

    @PUT("usuarios/negocios/{id}/verificar")
    suspend fun verificarNegocio(@Path("id") id: Long): NegocioDto

    @POST("usuarios/comerciales")
    suspend fun crearComercial(@Body req: CrearComercialRequest): UsuarioDto
}

interface CatalogoApi {
    @GET("catalogo/insumos")
    suspend fun listarInsumos(): List<InsumoDto>

    @GET("catalogo/insumos/{id}")
    suspend fun obtenerInsumo(@Path("id") id: Long): InsumoDto

    @POST("catalogo/insumos")
    suspend fun crearInsumo(@Body req: InsumoRequest): InsumoDto

    @PUT("catalogo/insumos/{id}")
    suspend fun actualizarInsumo(@Path("id") id: Long, @Body req: InsumoRequest): InsumoDto

    @DELETE("catalogo/insumos/{id}")
    suspend fun borrarInsumo(@Path("id") id: Long): Response<Unit>

    @GET("catalogo/lecciones")
    suspend fun listarLecciones(): List<LeccionDto>

    @GET("catalogo/lecciones/{id}")
    suspend fun obtenerLeccion(@Path("id") id: Long): LeccionDto

    @POST("catalogo/lecciones")
    suspend fun crearLeccion(@Body req: LeccionRequest): LeccionDto

    @PUT("catalogo/lecciones/{id}")
    suspend fun actualizarLeccion(@Path("id") id: Long, @Body req: LeccionRequest): LeccionDto

    @DELETE("catalogo/lecciones/{id}")
    suspend fun borrarLeccion(@Path("id") id: Long): Response<Unit>

    @PUT("catalogo/lecciones/{id}/receta")
    suspend fun guardarReceta(@Path("id") id: Long, @Body req: RecetaDto): RecetaDto

    @GET("catalogo/progreso")
    suspend fun listarProgreso(): List<ProgresoDto>

    @PUT("catalogo/progreso/{leccionId}")
    suspend fun actualizarProgreso(@Path("leccionId") leccionId: Long, @Body req: ProgresoRequest): ProgresoDto
}

interface PedidosApi {
    @POST("pedidos/pedidos")
    suspend fun crearPedido(@Body req: CrearPedidoRequest): PedidoDto

    @GET("pedidos/pedidos")
    suspend fun listarPedidos(): List<PedidoDto>

    @PUT("pedidos/pedidos/{id}/aprobar")
    suspend fun aprobarPedido(@Path("id") id: Long): PedidoDto

    @PUT("pedidos/pedidos/{id}/rechazar")
    suspend fun rechazarPedido(@Path("id") id: Long): PedidoDto

    @PUT("pedidos/pedidos/{id}/despachar")
    suspend fun despacharPedido(@Path("id") id: Long): PedidoDto

    @DELETE("pedidos/pedidos/{id}")
    suspend fun cancelarPedido(@Path("id") id: Long): PedidoDto

    @GET("pedidos/limite/{negocioId}")
    suspend fun consultarLimite(@Path("negocioId") negocioId: Long): LimiteDto

    @PUT("pedidos/limite/{negocioId}")
    suspend fun fijarLimite(@Path("negocioId") negocioId: Long, @Body req: LimiteDto): LimiteDto
}