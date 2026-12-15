package com.example.mastermartini.data.model

/** Receta de postre tal como la usa la app; no depende de cómo la entrega la API ni de cómo se guarda en Room. */
data class Postre(
    val id: String,
    val nombre: String,
    val imagenUrl: String?,
    val categoria: String?,
    val area: String?,
    /** null mientras solo se conoce el resumen del listado: el detalle se pide aparte. */
    val instrucciones: String?,
    val ingredientes: List<String>
)
