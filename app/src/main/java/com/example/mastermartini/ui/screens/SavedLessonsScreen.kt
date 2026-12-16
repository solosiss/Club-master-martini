package com.example.mastermartini.ui.screens

import androidx.compose.ui.Alignment
import com.example.mastermartini.ui.components.StatusBarScrim
import com.example.mastermartini.ui.components.BrandHeader
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.Icons
import com.example.mastermartini.ui.components.EmptyState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.data.model.Lesson
import com.example.mastermartini.data.model.User
import com.example.mastermartini.data.model.Postre
import com.example.mastermartini.ui.theme.*
import com.example.mastermartini.ui.theme.MartiniGreen

@Composable
fun SavedLessonsScreen(
    user: User,
    allLessons: List<Lesson>,
    onSelectLesson: (Lesson) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onNavigateBack: () -> Unit,
    postres: List<Postre> = emptyList(),
    onAbrirPostre: (Postre) -> Unit = {},
    onQuitarPostre: (Postre) -> Unit = {}
) {
    val savedLessons = allLessons.filter { user.favoriteLessonIds.contains(it.id) }
    var pestana by rememberSaveable { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(BakeryWarmBackground)
        ) {
            item {
                BrandHeader(
                    title = "Mis guardados",
                    onBack = onNavigateBack
                )
            }

            item {
                TabRow(selectedTabIndex = pestana) {
                    Tab(selected = pestana == 0, onClick = { pestana = 0 }, text = { Text("Videos (${savedLessons.size})") })
                    Tab(selected = pestana == 1, onClick = { pestana = 1 }, text = { Text("Recetas de postres (${postres.size})") })
                }
            }

            if (pestana == 0) {
                if (savedLessons.isEmpty()) item {
                    EmptyState(
                        icon = Icons.Default.BookmarkBorder,
                        title = "No tienes videos guardados",
                        message = "Toca el corazón en cualquier lección para tenerla siempre a mano en tu taller."
                    )
                }
                items(savedLessons, key = { "video-${it.id}" }) { lesson ->
                    LessonCard(
                        lesson = lesson,
                        isFavorite = true,
                        isCompleted = user.completedLessonIds.contains(lesson.id),
                        onCardClick = { onSelectLesson(lesson) },
                        onToggleFavorite = { onToggleFavorite(lesson.id) }
                    )
                }
            } else {
                if (postres.isEmpty()) item {
                    EmptyState(
                        icon = Icons.Default.BookmarkBorder,
                        title = "No tienes recetas guardadas",
                        message = "Toca el corazón en cualquier postre para tener su receta a mano."
                    )
                }
                items(postres, key = { "postre-${it.id}" }) { postre ->
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) {
                        TarjetaPostre(postre, guardado = true, onClick = { onAbrirPostre(postre) }, onAlternarFavorito = { onQuitarPostre(postre) })
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
        StatusBarScrim(Modifier.align(Alignment.TopStart))
    }
}
