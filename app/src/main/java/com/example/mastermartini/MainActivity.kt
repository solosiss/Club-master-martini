package com.example.mastermartini

import com.example.mastermartini.data.remote.ApiCallException
import com.example.mastermartini.ui.screens.PagoDialog
import com.example.mastermartini.ui.screens.PorPagar
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.mastermartini.data.model.Lesson
import com.example.mastermartini.data.model.Product
import com.example.mastermartini.data.model.SampleRequest
import com.example.mastermartini.data.model.User
import com.example.mastermartini.data.repository.BackendRepository
import com.example.mastermartini.ui.components.rememberAnimationsEnabled
import com.example.mastermartini.ui.screens.HomeScreen
import com.example.mastermartini.ui.screens.AdminScreen
import com.example.mastermartini.ui.screens.RecuperarScreen
import com.example.mastermartini.ui.screens.LoginScreen
import com.example.mastermartini.ui.screens.NuevaLeccionScreen
import com.example.mastermartini.ui.screens.NuevoProductoScreen
import com.example.mastermartini.ui.screens.PostresScreen
import com.example.mastermartini.ui.viewmodel.PostresViewModel
import com.example.mastermartini.ui.viewmodel.PostresViewModelFactory
import com.example.mastermartini.data.local.AppDatabase
import com.example.mastermartini.data.remote.MealApi
import com.example.mastermartini.data.repository.PostresRepository
import com.example.mastermartini.data.translate.TraductorMlKit
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mastermartini.ui.screens.ProductCatalogScreen
import com.example.mastermartini.ui.screens.ProfileScreen
import com.example.mastermartini.ui.screens.RegisterScreen
import com.example.mastermartini.ui.screens.SavedLessonsScreen
import com.example.mastermartini.ui.screens.SplashScreen
import com.example.mastermartini.ui.screens.VideoDetailScreen
import com.example.mastermartini.ui.theme.MastermartiniTheme
import kotlinx.coroutines.launch

sealed class AppScreen {
    object Splash : AppScreen()
    object Login : AppScreen()
    object Register : AppScreen()
    object Main : AppScreen()
    data class VideoDetail(val lesson: Lesson) : AppScreen()
    object Profile : AppScreen()
    object Admin : AppScreen()
    object Recuperar : AppScreen()
    data class EditLesson(val lesson: Lesson) : AppScreen()
    data class EditProduct(val product: Product) : AppScreen()
    object NewLesson : AppScreen()
    object NewProduct : AppScreen()
    object Postres : AppScreen()
    object MisPedidos : AppScreen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val backend = BackendRepository(applicationContext)

        setContent {
            ClubMasterMartiniApp(backend = backend)
        }
    }
}

@Composable
fun ClubMasterMartiniApp(backend: BackendRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val postresRepo = remember(context) { PostresRepository(MealApi.create(), AppDatabase.obtener(context).postreDao(), TraductorMlKit()) }

    var currentUser by remember { mutableStateOf<User?>(null) }
    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Splash) }
    var currentMainTab by remember { mutableIntStateOf(0) }
    var loginError by remember { mutableStateOf<String?>(null) }
    var adminLogin by remember { mutableStateOf(false) }
    var adminTab by remember { mutableIntStateOf(-1) }

    var lessons by remember { mutableStateOf<List<Lesson>>(emptyList()) }
    var catalog by remember { mutableStateOf<List<Product>>(emptyList()) }
    var sampleRequestsState by remember { mutableStateOf<List<SampleRequest>>(emptyList()) }

    var splashDone by remember { mutableStateOf(false) }
    var sessionChecked by remember { mutableStateOf(false) }

    suspend fun loadAppData(user: User) {
        backend.loadProducts().onSuccess { catalog = it }
        backend.loadLessons().onSuccess { lessons = it }
        // El administrador ve los pedidos en su propio panel, no en el perfil de un negocio
        if (user.role != "ADMIN") backend.loadSampleRequests(user).onSuccess { sampleRequestsState = it }
    }

    // Al abrir la app: si hay token guardado, renueva la sesión y carga datos del backend
    LaunchedEffect(Unit) {
        if (backend.hasSavedToken()) {
            backend.renewSession().onSuccess { user ->
                currentUser = user
                loadAppData(user)
            }
        }
        sessionChecked = true
    }

    // Sale del Splash solo cuando terminó la animación Y se revisó la sesión
    LaunchedEffect(splashDone, sessionChecked) {
        if (splashDone && sessionChecked && currentScreen is AppScreen.Splash) {
            currentScreen = when {
                currentUser?.role == "ADMIN" -> AppScreen.Admin
                currentUser != null -> AppScreen.Main
                else -> AppScreen.Login
            }
        }
    }

    fun toggleFavorite(lesson: Lesson) {
        val user = currentUser ?: return
        val newFav = !user.favoriteLessonIds.contains(lesson.id)
        val updatedFavs = if (newFav) user.favoriteLessonIds + lesson.id else user.favoriteLessonIds - lesson.id
        currentUser = user.copy(favoriteLessonIds = updatedFavs)
        lesson.backendId?.let { id ->
            scope.launch {
                backend.updateProgress(id, guardada = newFav).onFailure { e ->
                    Toast.makeText(context, e.message ?: "Error al guardar", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun toggleCompleted(lesson: Lesson) {
        val user = currentUser ?: return
        val newComp = !user.completedLessonIds.contains(lesson.id)
        val updatedComp = if (newComp) user.completedLessonIds + lesson.id else user.completedLessonIds - lesson.id
        currentUser = user.copy(completedLessonIds = updatedComp)
        lesson.backendId?.let { id ->
            scope.launch {
                backend.updateProgress(id, completada = newComp).onFailure { e ->
                    Toast.makeText(context, e.message ?: "Error al actualizar progreso", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    var porPagar by remember { mutableStateOf<PorPagar?>(null) }
    var pidiendo by remember { mutableStateOf(false) }

    // El backend decide si toca pagar: sin medio de pago responde PAGO_REQUERIDO y ahí se abre el portal
    fun pedir(user: User, items: List<Pair<Long, Int>>, notes: String, onDone: () -> Unit = {}, metodo: String? = null) {
        if (pidiendo || items.isEmpty()) return
        pidiendo = true
        scope.launch {
            backend.createSampleRequest(items, user.address, notes, metodo)
                .onSuccess {
                    porPagar = null
                    onDone()
                    Toast.makeText(context, "Solicitud enviada a Master Martini.", Toast.LENGTH_LONG).show()
                    backend.loadSampleRequests(user).onSuccess { sampleRequestsState = it }
                }
                .onFailure { e ->
                    if (metodo == null && (e as? ApiCallException)?.codigo == "PAGO_REQUERIDO") porPagar = PorPagar(items, notes, onDone)
                    else Toast.makeText(context, e.message ?: "No se pudo crear el pedido", Toast.LENGTH_LONG).show()
                }
            pidiendo = false
        }
    }

    porPagar?.let { p ->
        val user = currentUser
        if (user != null) PagoDialog(
            unidades = p.items.sumOf { it.second },
            ocupado = pidiendo,
            onPagar = { metodo -> pedir(user, p.items, p.notes, p.onDone, metodo) },
            onCerrar = { porPagar = null }
        )
    }

    BackHandler(enabled = (currentScreen is AppScreen.Main && currentMainTab != 0) || (currentScreen !is AppScreen.Login && currentScreen !is AppScreen.Main && currentScreen !is AppScreen.Splash)) {
        when (currentScreen) {
            is AppScreen.Main -> currentMainTab = 0
            is AppScreen.VideoDetail -> currentScreen = AppScreen.Main
            is AppScreen.Profile -> currentScreen = AppScreen.Main
            is AppScreen.Register, is AppScreen.Recuperar -> currentScreen = AppScreen.Login
            is AppScreen.NewLesson -> currentScreen = AppScreen.Admin
            is AppScreen.NewProduct -> currentScreen = AppScreen.Admin
            is AppScreen.EditLesson, is AppScreen.EditProduct -> currentScreen = AppScreen.Admin
            is AppScreen.Postres -> currentScreen = AppScreen.Main
            is AppScreen.MisPedidos -> currentScreen = AppScreen.Profile
            else -> {}
        }
    }

    var carrito by remember(currentUser?.id) { mutableStateOf(mapOf<String, Int>()) }

    MastermartiniTheme(largeText = currentUser?.largeTextEnabled == true) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val animate = rememberAnimationsEnabled()
            Crossfade(
                targetState = currentScreen,
                animationSpec = tween(if (animate) 130 else 0),
                label = "pantalla"
            ) { screen ->
                when (screen) {
                    is AppScreen.Splash -> {
                        SplashScreen(onFinished = { splashDone = true })
                    }

                    is AppScreen.Login -> {
                        LoginScreen(
                            onLoginSuccess = { email, pass ->
                                scope.launch {
                                    loginError = null
                                    val result = if (adminLogin) backend.adminLogin(email, pass) else backend.login(email, pass, acceso = "NEGOCIO")
                                    if (result.isSuccess) {
                                        val user = result.getOrNull()!!
                                        currentUser = user
                                        loadAppData(user)
                                        currentScreen = if (user.role == "ADMIN") AppScreen.Admin else AppScreen.Main
                                    } else {
                                        loginError = result.exceptionOrNull()?.message ?: "Error al iniciar sesión"
                                    }
                                }
                            },
                            onNavigateToRegister = {
                                loginError = null
                                currentScreen = AppScreen.Register
                            },
                            errorMessage = loginError,
                            adminMode = adminLogin,
                            onToggleAdminMode = { adminLogin = !adminLogin; loginError = null },
                            onForgotPassword = { loginError = null; currentScreen = AppScreen.Recuperar }
                        )
                    }

                    is AppScreen.Recuperar -> {
                        RecuperarScreen(backend = backend, onBack = { currentScreen = AppScreen.Login })
                    }

                    is AppScreen.Register -> {
                        RegisterScreen(
                            onRegisterSuccess = { newUser, pass ->
                                scope.launch {
                                    val result = backend.registerBusiness(newUser, pass)
                                    if (result.isSuccess) {
                                        val user = result.getOrNull()!!
                                        currentUser = user
                                        loadAppData(user)
                                        currentScreen = AppScreen.Main
                                    } else {
                                        val msg = result.exceptionOrNull()?.message ?: "Error al registrar"
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            onNavigateBack = {
                                currentScreen = AppScreen.Login
                            }
                        )
                    }

                    is AppScreen.Main -> {
                        val user = currentUser
                        if (user == null) {
                            currentScreen = AppScreen.Login
                        } else {
                            val recommended = remember(lessons, user.businessType) {
                                val direct = lessons.filter { it.recommendedFor.contains(user.businessType) }
                                direct.ifEmpty { lessons }
                            }
                            val postresViewModel: PostresViewModel = viewModel(factory = PostresViewModelFactory(postresRepo))
                            val postresGuardados by postresViewModel.favoritos.collectAsState()
                            Crossfade(
                                targetState = currentMainTab,
                                animationSpec = tween(if (animate) 130 else 0),
                                label = "pestaña"
                            ) { tab ->
                                when (tab) {
                                    0 -> {
                                        HomeScreen(
                                            user = user,
                                            lessons = lessons,
                                            recommendedLessons = recommended,
                                            onSelectLesson = { lesson ->
                                                currentScreen = AppScreen.VideoDetail(lesson)
                                            },
                                            onToggleFavorite = { lessonId ->
                                                lessons.firstOrNull { it.id == lessonId }?.let { toggleFavorite(it) }
                                            },
                                            onNavigateToCatalog = {
                                                currentMainTab = 1
                                            },
                                            onOpenPostres = { currentScreen = AppScreen.Postres },
                                            postresGuardados = postresGuardados.size,
                                            sampleRequests = sampleRequestsState,
                                            currentTab = currentMainTab,
                                            onSelectTab = { selectedTab ->
                                                if (selectedTab == 3) {
                                                    currentScreen = AppScreen.Profile
                                                } else {
                                                    currentMainTab = selectedTab
                                                }
                                            }
                                        )
                                    }

                                    1 -> {
                                        ProductCatalogScreen(
                                            user = user,
                                            products = catalog,
                                            quantities = carrito,
                                            onQuantities = { carrito = it },
                                            onRequestSamples = { items, notes, onDone ->
                                                pedir(user, items.mapNotNull { (p, n) -> p.backendId?.let { it to n } }, notes, onDone)
                                            },
                                            onNavigateBack = { currentMainTab = 0 }
                                        )
                                    }

                                    2 -> {
                                        SavedLessonsScreen(
                                            user = user,
                                            allLessons = lessons,
                                            onSelectLesson = { lesson ->
                                                currentScreen = AppScreen.VideoDetail(lesson)
                                            },
                                            onToggleFavorite = { lessonId ->
                                                lessons.firstOrNull { it.id == lessonId }?.let { toggleFavorite(it) }
                                            },
                                            onNavigateBack = { currentMainTab = 0 },
                                            postres = postresGuardados,
                                            onAbrirPostre = {
                                                postresViewModel.abrir(it)
                                                currentScreen = AppScreen.Postres
                                            },
                                            onQuitarPostre = postresViewModel::alternarFavorito
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is AppScreen.VideoDetail -> {
                        val user = currentUser
                        if (user == null) {
                            currentScreen = AppScreen.Login
                        } else {
                            var detailLesson by remember(screen.lesson.id) { mutableStateOf(screen.lesson) }
                            LaunchedEffect(screen.lesson.id) {
                                val id = screen.lesson.backendId
                                if (id != null && detailLesson.recipe == null && detailLesson.hasRecipe) {
                                    backend.loadLessonDetail(id).onSuccess { detailLesson = it }
                                }
                            }

                            val isFav = user.favoriteLessonIds.contains(detailLesson.id)
                            val isComp = user.completedLessonIds.contains(detailLesson.id)

                            VideoDetailScreen(
                                lesson = detailLesson,
                                user = user,
                                isFavorite = isFav,
                                isCompleted = isComp,
                                onNavigateBack = { currentScreen = AppScreen.Main },
                                onToggleFavorite = { toggleFavorite(detailLesson) },
                                onToggleCompleted = { toggleCompleted(detailLesson) },
                                onRequestSample = { product ->
                                    if ((carrito[product.id] ?: 0) == 0) carrito = carrito + (product.id to 1)
                                    currentMainTab = 1
                                    currentScreen = AppScreen.Main
                                }
                            )
                        }
                    }

                    is AppScreen.Profile -> {
                        val user = currentUser
                        if (user == null) {
                            currentScreen = AppScreen.Login
                        } else {
                            ProfileScreen(
                                user = user,
                                sampleRequests = sampleRequestsState,
                                onOpenOrders = { currentScreen = AppScreen.MisPedidos },
                                onUpdateUser = { updated ->
                                    val previous = user
                                    currentUser = updated
                                    scope.launch {
                                        backend.updateProfile(updated, previous).onSuccess { refreshed ->
                                            currentUser = refreshed
                                        }.onFailure { e ->
                                            currentUser = previous
                                            Toast.makeText(context, e.message ?: "Error al actualizar perfil", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                onLogout = {
                                    backend.logout()
                                    currentUser = null
                                    lessons = emptyList()
                                    catalog = emptyList()
                                    sampleRequestsState = emptyList()
                                    currentScreen = AppScreen.Login
                                    currentMainTab = 0
                                },
                                onNavigateBack = { currentScreen = AppScreen.Main }
                            )
                        }
                    }

                    is AppScreen.Admin -> {
                        AdminScreen(
                            backend = backend,
                            lessons = lessons,
                            products = catalog,
                            onEditLesson = { l ->
                                // La lista no trae la receta: se pide el detalle antes de abrir el editor
                                scope.launch {
                                    backend.loadLessonDetail(l.backendId ?: return@launch)
                                        .onSuccess { currentScreen = AppScreen.EditLesson(it) }
                                        .onFailure { android.widget.Toast.makeText(context, it.message ?: "No se pudo abrir la lección", android.widget.Toast.LENGTH_LONG).show() }
                                }
                            },
                            onEditProduct = { currentScreen = AppScreen.EditProduct(it) },
                            tab = adminTab,
                            onTabChange = { adminTab = it },
                            onNewLesson = { currentScreen = AppScreen.NewLesson },
                            onNewProduct = { currentScreen = AppScreen.NewProduct },
                            onLessonsChanged = { scope.launch { backend.loadLessons().onSuccess { lessons = it } } },
                            onProductsChanged = { scope.launch { backend.loadProducts().onSuccess { catalog = it } } },
                            onLogout = {
                                backend.logout()
                                currentUser = null
                                lessons = emptyList()
                                catalog = emptyList()
                                adminLogin = false
                                adminTab = -1
                                currentScreen = AppScreen.Login
                            }
                        )
                    }

                    is AppScreen.NewLesson -> {
                        NuevaLeccionScreen(
                            backend = backend,
                            products = catalog,
                            categoriasExistentes = lessons.map { it.category }.distinct(),
                            onBack = { currentScreen = AppScreen.Admin },
                            onPublished = {
                                scope.launch { backend.loadLessons().onSuccess { lessons = it } }
                                currentScreen = AppScreen.Admin
                            }
                        )
                    }

                    is AppScreen.EditLesson -> {
                        NuevaLeccionScreen(
                            backend = backend,
                            products = catalog,
                            categoriasExistentes = lessons.map { it.category }.distinct(),
                            onBack = { currentScreen = AppScreen.Admin },
                            onPublished = {
                                scope.launch { backend.loadLessons().onSuccess { lessons = it } }
                                currentScreen = AppScreen.Admin
                            },
                            editar = screen.lesson
                        )
                    }

                    is AppScreen.EditProduct -> {
                        NuevoProductoScreen(
                            backend = backend,
                            existingNames = catalog.map { it.name },
                            onBack = { currentScreen = AppScreen.Admin },
                            onCreated = {
                                scope.launch { backend.loadProducts().onSuccess { catalog = it } }
                                currentScreen = AppScreen.Admin
                            },
                            editar = screen.product
                        )
                    }

                    is AppScreen.MisPedidos -> {
                        com.example.mastermartini.ui.screens.MisPedidosScreen(
                            backend = backend,
                            catalogo = catalog,
                            onBack = { currentScreen = AppScreen.Profile }
                        )
                    }

                    is AppScreen.Postres -> {
                        val postresViewModel: PostresViewModel = viewModel(factory = PostresViewModelFactory(postresRepo))
                        PostresScreen(viewModel = postresViewModel, onBack = { currentScreen = AppScreen.Main })
                    }

                    is AppScreen.NewProduct -> {
                        NuevoProductoScreen(
                            backend = backend,
                            existingNames = catalog.map { it.name },
                            onBack = { currentScreen = AppScreen.Admin },
                            onCreated = {
                                scope.launch { backend.loadProducts().onSuccess { catalog = it } }
                                currentScreen = AppScreen.Admin
                            }
                        )
                    }
                }
            }
        }
    }
}