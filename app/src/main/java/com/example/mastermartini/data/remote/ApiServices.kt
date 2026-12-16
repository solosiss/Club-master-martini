package com.example.mastermartini.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Multipart
import retrofit2.http.Part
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

    @GET("usuarios/negocios")
    suspend fun listarNegocios(): List<NegocioDto>

    @PUT("usuarios/negocios/{id}/rechazar")
    suspend fun rechazarNegocio(@Path("id") id: Long): NegocioDto

    @PUT("usuarios/negocios/{id}/verificar")
    suspend fun verificarNegocio(@Path("id") id: Long): NegocioDto
}

interface VideosApi {
    @GET("videos/videos")
    suspend fun listarVideos(): List<VideoDto>

    @Multipart
    @POST("videos/videos")
    suspend fun subirVideo(
        @Part("leccionId") leccionId: RequestBody,
        @Part video: MultipartBody.Part,
        @Part miniatura: MultipartBody.Part?
    ): VideoDto

    @DELETE("videos/videos/{leccionId}")
    suspend fun borrarVideo(@Path("leccionId") leccionId: Long): Response<Unit>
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

    @PUT("catalogo/insumos/{id}/imagen")
    suspend fun subirImagenInsumo(@Path("id") id: Long, @Body jpeg: okhttp3.RequestBody): InsumoDto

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

    @PUT("pedidos/pedidos/{id}/rechazar")
    suspend fun rechazarPedido(@Path("id") id: Long): PedidoDto

    @PUT("pedidos/pedidos/{id}/estado/{estado}")
    suspend fun cambiarEstadoPedido(@Path("id") id: Long, @Path("estado") estado: String): PedidoDto

    @DELETE("pedidos/pedidos/{id}")
    suspend fun cancelarPedido(@Path("id") id: Long): PedidoDto

    @GET("pedidos/limite/{negocioId}")
    suspend fun consultarLimite(@Path("negocioId") negocioId: Long): LimiteDto

    @PUT("pedidos/limite/{negocioId}")
    suspend fun fijarLimite(@Path("negocioId") negocioId: Long, @Body req: LimiteDto): LimiteDto
}