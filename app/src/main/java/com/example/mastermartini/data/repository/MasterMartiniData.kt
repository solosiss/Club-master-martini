package com.example.mastermartini.data.repository

import com.example.mastermartini.R
import com.example.mastermartini.data.model.BusinessType
import com.example.mastermartini.data.model.Lesson
import com.example.mastermartini.data.model.Product

/**
 * Videos y miniaturas: canal oficial de YouTube @mastermartinichile.
 * Insumos: los que nombran las descripciones de cada video, más el recuadro de ingredientes que se ve en el pancake.
 * Imágenes: martinibox.cl (Caravella, Bravo Crem y Caravella Deco = línea Carnevale, esta última POR CONFIRMAR),
 * Jumbo (Orasì Barista) y un distribuidor (Nocciola). Delice y la base de helados aún no tienen imagen.
 * Descripciones de producto, tips y dificultad son de ejemplo. Duración 0 = desconocida, la UI la oculta.
 */
object MasterMartiniData {

    val PRODUCTS = listOf(
        Product(
            id = "prod_caravella",
            name = "Chocolate Caravella",
            description = "Chocolate para moldeo y bañado, en discos y chips.",
            imageRes = R.drawable.prod_caravella
        ),
        Product(
            id = "prod_caravella_nocciola",
            name = "Caravella Nocciola",
            description = "Crema de avellanas para rellenos y coberturas.",
            imageRes = R.drawable.prod_caravella_nocciola
        ),
        Product(
            id = "prod_caravella_deco",
            name = "Caravella Deco",
            description = "Coberturas de colores y sabores para decorar.",
            imageRes = R.drawable.prod_caravella_deco
        ),
        Product(
            id = "prod_delice_chantilly",
            name = "Delice Crema Chantilly Instantánea",
            description = "Crema chantilly en polvo: se prepara con agua."
        ),
        Product(
            id = "prod_bravo_crem",
            name = "Bravo Crem",
            description = "Crema vegetal para montar y para cocinar.",
            imageRes = R.drawable.prod_bravo_crem
        ),
        Product(
            id = "prod_orasi_barista",
            name = "Orasì Barista",
            description = "Bebida vegetal pensada para cafetería.",
            imageRes = R.drawable.prod_orasi_barista
        ),
        Product(
            id = "prod_base_helados",
            name = "Base para helados Martini Gelato",
            description = "Bases para preparar helado artesanal: base blanca y base Orasì Soya."
        )
    )

    val LESSONS = listOf(
        Lesson(
            id = "les_01",
            title = "Pancake de Avena y Plátano con Chef Lili Cañete",
            description = "Receta simple de desayuno del programa Sabores, Zona Latina, preparada por la chef Lili Cañete.",
            category = "Recetas",
            chefName = "Chef Lili Cañete",
            durationSeconds = 0,
            durationFormatted = "",
            youtubeVideoId = "Dz20QKTeK5I",
            difficulty = "Básico",
            recommendedFor = listOf(BusinessType.PANADERIA_PASTELERIA, BusinessType.RETAIL),
            productsUsed = listOf(PRODUCTS[0], PRODUCTS[1])
        ),
        Lesson(
            id = "les_02",
            title = "Tips y Usos del Chocolate con Chef Lili Cañete",
            description = "Consejos para trabajar y aprovechar el chocolate en preparaciones de pastelería.",
            category = "Chocolatería",
            chefName = "Chef Lili Cañete",
            durationSeconds = 0,
            durationFormatted = "",
            youtubeVideoId = "v_WinlHRQt0",
            difficulty = "Básico",
            recommendedFor = listOf(BusinessType.CHOCOLATERIA),
            productsUsed = listOf(PRODUCTS[0])
        ),
        Lesson(
            id = "les_03",
            title = "¡Qué fácil es con Chocolate Caravella!",
            description = "Cómo usar el chocolate Caravella en preparaciones del día a día.",
            category = "Chocolatería",
            chefName = "Equipo Master Martini",
            durationSeconds = 0,
            durationFormatted = "",
            youtubeVideoId = "C1HaDB9US_Y",
            difficulty = "Básico",
            recommendedFor = listOf(BusinessType.CHOCOLATERIA, BusinessType.PANADERIA_PASTELERIA),
            productsUsed = listOf(PRODUCTS[0])
        ),
        Lesson(
            id = "les_04",
            title = "Torta Chocolate Avellana con Caravella Deco",
            description = "Armado de una torta de chocolate y avellana con cobertura Caravella.",
            category = "Pastelería",
            chefName = "Equipo Master Martini",
            durationSeconds = 0,
            durationFormatted = "",
            youtubeVideoId = "ZwOkabO177M",
            difficulty = "Básico",
            recommendedFor = listOf(BusinessType.PANADERIA_PASTELERIA, BusinessType.CHOCOLATERIA),
            productsUsed = listOf(PRODUCTS[1], PRODUCTS[2])
        ),
        Lesson(
            id = "les_05",
            title = "¿Cómo utilizar crema pastelera, merengue o crema chantilly en polvo? | Delice",
            description = "Uso de las preparaciones en polvo Delice para cremas y merengues.",
            category = "Rellenos y Cremas",
            chefName = "Equipo Master Martini",
            durationSeconds = 0,
            durationFormatted = "",
            youtubeVideoId = "1U1twaw6bP0",
            difficulty = "Básico",
            recommendedFor = listOf(BusinessType.PANADERIA_PASTELERIA),
            productsUsed = listOf(PRODUCTS[3])
        ),
        Lesson(
            id = "les_06",
            title = "¿Cómo utilizar la crema Vegetal? | Bravo Crem Azucarada",
            description = "Guía de uso de la crema vegetal Bravo Crem azucarada para batir.",
            category = "Cremas Vegetales",
            chefName = "Equipo Master Martini",
            durationSeconds = 0,
            durationFormatted = "",
            youtubeVideoId = "3n-h0n7Ttks",
            difficulty = "Básico",
            recommendedFor = listOf(BusinessType.PANADERIA_PASTELERIA, BusinessType.FOOD_SERVICE),
            productsUsed = listOf(PRODUCTS[4])
        ),
        Lesson(
            id = "les_07",
            title = "Helado Artesanal Frutos del Bosque | Gelato Martini",
            description = "Preparación de helado artesanal de frutos del bosque con base Martini Gelato.",
            category = "Heladería",
            chefName = "Equipo Master Martini",
            durationSeconds = 0,
            durationFormatted = "",
            youtubeVideoId = "R2N_oOG0xI8",
            difficulty = "Básico",
            recommendedFor = listOf(BusinessType.GELATERIA),
            productsUsed = listOf(PRODUCTS[6])
        ),
        Lesson(
            id = "les_08",
            title = "Helado Artesanal de Avellana | Base Blanca Martini Gelato",
            description = "Receta de helado de avellana a partir de la base blanca Martini Gelato.",
            category = "Heladería",
            chefName = "Equipo Master Martini",
            durationSeconds = 0,
            durationFormatted = "",
            youtubeVideoId = "KhhA9pAJZxA",
            difficulty = "Básico",
            recommendedFor = listOf(BusinessType.GELATERIA),
            productsUsed = listOf(PRODUCTS[6])
        ),
        Lesson(
            id = "les_09",
            title = "Lomo Strogonoff | Bravo Crem Cocina",
            description = "Plato de fondo con crema vegetal Bravo Crem Cocina, pensado para servicio de alto volumen.",
            category = "Cocina",
            chefName = "Equipo Master Martini",
            durationSeconds = 0,
            durationFormatted = "",
            youtubeVideoId = "Qwv-Uxbivqw",
            difficulty = "Básico",
            recommendedFor = listOf(BusinessType.FOOD_SERVICE),
            productsUsed = listOf(PRODUCTS[4])
        ),
        Lesson(
            id = "les_10",
            title = "Panna Cotta | Orasì Barista",
            description = "Postre frío con Orasì Barista, una alternativa vegetal para cafés y restaurantes.",
            category = "Postres",
            chefName = "Equipo Master Martini",
            durationSeconds = 0,
            durationFormatted = "",
            youtubeVideoId = "CdSAJaKY1cY",
            difficulty = "Básico",
            recommendedFor = listOf(BusinessType.FOOD_SERVICE, BusinessType.PANADERIA_PASTELERIA),
            productsUsed = listOf(PRODUCTS[5])
        )
    )
}
