package com.example.mastermartini.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mastermartini.data.model.Postre
import com.example.mastermartini.data.repository.PostresRepository
import com.example.mastermartini.util.FormValidators
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Todo lo que la pantalla necesita para dibujarse; la pantalla solo lee esto y avisa de lo que hace la persona. */
data class PostresUiState(
    val cargando: Boolean = false,
    val postres: List<Postre> = emptyList(),
    val error: String? = null,
    val consulta: String = "",
    val errorConsulta: String? = null,
    val seleccionado: Postre? = null,
    val cargandoDetalle: Boolean = false,
    val errorDetalle: String? = null
)

class PostresViewModel(private val repo: PostresRepository) : ViewModel() {
    private val _estado = MutableStateFlow(PostresUiState())
    val estado: StateFlow<PostresUiState> = _estado.asStateFlow()

    /** Postres guardados en el teléfono (Room): se actualiza sola cuando se guarda o se quita uno. */
    val favoritos: StateFlow<List<Postre>> = repo.favoritos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var trabajo: Job? = null

    init {
        cargar()
    }

    fun cambiarConsulta(texto: String) {
        _estado.update { it.copy(consulta = texto, errorConsulta = null) }
    }

    /** La regla de la búsqueda vive en FormValidators (fuera de la UI); aquí solo se decide qué hacer con el resultado. */
    fun buscar() {
        val consulta = _estado.value.consulta
        val error = FormValidators.searchQuery(consulta)
        if (error != null) {
            _estado.update { it.copy(errorConsulta = error) }
            return
        }
        if (consulta.isBlank()) cargar() else ejecutar { repo.buscar(consulta) }
    }

    fun cargar() = ejecutar { repo.cargarPostres() }

    private fun ejecutar(llamada: suspend () -> Result<List<Postre>>) {
        trabajo?.cancel()
        trabajo = viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            llamada()
                .onSuccess { lista -> _estado.update { it.copy(cargando = false, postres = lista) } }
                .onFailure { e -> _estado.update { it.copy(cargando = false, error = e.message) } }
        }
    }

    /** Abre el detalle. Si el postre ya viene completo (por ejemplo, uno guardado) no se vuelve a pedir a la red. */
    fun abrir(postre: Postre) {
        val completo = postre.instrucciones != null
        _estado.update { it.copy(seleccionado = postre, cargandoDetalle = !completo, errorDetalle = null) }
        if (completo) return
        viewModelScope.launch {
            repo.detalle(postre.id)
                .onSuccess { detalle ->
                    _estado.update {
                        if (it.seleccionado?.id == detalle.id) it.copy(seleccionado = detalle, cargandoDetalle = false) else it
                    }
                }
                .onFailure { e ->
                    _estado.update {
                        if (it.seleccionado?.id == postre.id) it.copy(cargandoDetalle = false, errorDetalle = e.message) else it
                    }
                }
        }
    }

    fun cerrarDetalle() {
        _estado.update { it.copy(seleccionado = null, cargandoDetalle = false, errorDetalle = null) }
    }

    /** Guarda o quita un postre. Al guardar uno que solo tiene el resumen, primero intenta traer la receta completa. */
    fun alternarFavorito(postre: Postre) {
        viewModelScope.launch {
            val yaGuardado = repo.favoritos().first().any { it.id == postre.id }
            if (yaGuardado) {
                repo.quitar(postre.id)
            } else {
                val completo = if (postre.instrucciones == null) repo.detalle(postre.id).getOrNull() ?: postre else postre
                repo.guardar(completo)
            }
        }
    }
}

class PostresViewModelFactory(private val repo: PostresRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = PostresViewModel(repo) as T
}
