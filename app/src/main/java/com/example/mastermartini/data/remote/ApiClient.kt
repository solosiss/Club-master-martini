package com.example.mastermartini.data.remote

import com.example.mastermartini.BuildConfig
import com.google.gson.Gson
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiCallException(
    val statusCode: Int?,
    val codigo: String,
    override val message: String
) : Exception(message)

class ApiClient(private val session: SessionStore, baseUrl: String = BuildConfig.API_BASE_URL) {
    private val gson = Gson()

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val reqBuilder = chain.request().newBuilder()
            session.token?.let { reqBuilder.header("Authorization", "Bearer $it") }
            chain.proceed(reqBuilder.build())
        }
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            }
        }
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttp)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    val usuarios: UsuariosApi = retrofit.create(UsuariosApi::class.java)
    val catalogo: CatalogoApi = retrofit.create(CatalogoApi::class.java)
    val pedidos: PedidosApi = retrofit.create(PedidosApi::class.java)
    // Los videos pueden ser pesados: la subida tiene más tiempo que el resto de las llamadas.
    private val retrofitVideos = retrofit.newBuilder()
        .client(okHttp.newBuilder().readTimeout(10, TimeUnit.MINUTES).writeTimeout(10, TimeUnit.MINUTES).build())
        .build()
    val videos: VideosApi = retrofitVideos.create(VideosApi::class.java)

    suspend fun <T> call(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: HttpException) {
        val raw = e.response()?.errorBody()?.string()
        val parsed = runCatching { gson.fromJson(raw, ApiErrorResponse::class.java) }.getOrNull()
        val codigo = parsed?.codigo ?: "HTTP_${e.code()}"
        val mensaje = parsed?.mensaje?.takeIf { it.isNotBlank() } ?: "Error del servidor (${e.code()})."
        Result.failure(ApiCallException(e.code(), codigo, mensaje))
    } catch (e: IOException) {
        Result.failure(ApiCallException(null, "SIN_CONEXION", "No se pudo conectar al servidor. Revisa tu conexión Wi-Fi."))
    } catch (e: Exception) {
        Result.failure(ApiCallException(null, "ERROR_INESPERADO", e.message ?: "Ocurrió un error inesperado."))
    }
}