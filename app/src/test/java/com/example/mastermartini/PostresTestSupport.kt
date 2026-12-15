package com.example.mastermartini

import com.example.mastermartini.data.local.PostreDao
import com.example.mastermartini.data.local.PostreEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** DAO falso en memoria: cumple el mismo contrato que el de Room, sin necesitar un teléfono ni una base de datos real. */
class FakePostreDao : PostreDao {
    private val filas = MutableStateFlow<List<PostreEntity>>(emptyList())

    override fun observarTodos(): Flow<List<PostreEntity>> = filas

    override suspend fun guardar(postre: PostreEntity) {
        filas.value = (filas.value.filter { it.id != postre.id } + postre).sortedByDescending { it.guardadoEn }
    }

    override suspend fun borrar(id: String) {
        filas.value = filas.value.filter { it.id != id }
    }
}

/** Respuestas de ejemplo con la misma forma que entrega TheMealDB (campos tomados de una respuesta real). */
object PostresJson {
    val listado = """{"meals":[
        {"strMeal":"Alfajores","strMealThumb":"https://www.themealdb.com/images/a.jpg","idMeal":"53138","strArea":"Argentina","strCountry":"Argentina"},
        {"strMeal":"Apple Frangipan Tart","strMealThumb":"https://www.themealdb.com/images/b.jpg","idMeal":"52768","strArea":"British","strCountry":"UK"}
    ]}"""

    val busqueda = """{"meals":[
        {"idMeal":"52776","strMeal":"Chocolate Gateau","strCategory":"Dessert","strArea":"France","strInstructions":"Mezclar y hornear.","strMealThumb":"https://www.themealdb.com/images/c.jpg","strIngredient1":"Plain chocolate","strIngredient2":"Butter","strIngredient3":"","strIngredient4":null,"strMeasure1":"250g","strMeasure2":"175g","strMeasure3":"","strMeasure4":null},
        {"idMeal":"52812","strMeal":"Beef Brisket","strCategory":"Beef","strArea":"British","strInstructions":"Cocer.","strMealThumb":"https://www.themealdb.com/images/d.jpg","strIngredient1":"Beef","strMeasure1":"1kg"}
    ]}"""

    val detalle = """{"meals":[
        {"idMeal":"53138","strMeal":"Alfajores","strCategory":"Dessert","strArea":"Argentina","strInstructions":"  Batir la mantequilla y armar.  ","strMealThumb":"https://www.themealdb.com/images/a.jpg","strIngredient1":"Butter","strIngredient2":"Flour","strIngredient3":"Dulce de leche","strIngredient4":"","strIngredient5":null,"strMeasure1":"200g","strMeasure2":"2 cups","strMeasure3":"","strMeasure4":"","strMeasure5":null}
    ]}"""

    const val sinResultados = """{"meals":null}"""
}
