package com.example.sproutly

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.google.accompanist.navigation.animation.AnimatedNavHost
import com.google.accompanist.navigation.animation.composable
import com.google.accompanist.navigation.animation.rememberAnimatedNavController
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.text.SimpleDateFormat
import kotlin.math.cos
import kotlin.math.PI
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults


// 1. МОДЕЛИ И ХРАНИЛИЩЕ
data class PlantModel(
    val id: Int,
    var title: String,
    val scientificName: String,
    val imageRes: Int,
    var wateringDays: Int,
    var wateringInfo: String,
    var lightInfo: String,
    var lastWateredDate: String = "2025-12-10"
)

sealed class PlantAction {
    data class EditName(val newName: String) : PlantAction()
    object Delete : PlantAction()
    object EditDescription : PlantAction()
}

data class PlantScheduleEvent(
    val date: String,
    val plantTitle: String,
    val type: EventType
)

enum class EventType {
    WATERING, FERTILIZING, REPOTTING
}

data class PlantCategory(
    val name: String,
    val iconRes: Int,
    val route: String
)

object DateUtils {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun calculateNextWateringDate(lastWatered: String?, intervalDays: Int): String {
        return try {
            if (lastWatered.isNullOrBlank()) {
                return dateFormat.format(Date())
            }

            val calendar = Calendar.getInstance()
            val date = dateFormat.parse(lastWatered)

            if (date == null) {
                return dateFormat.format(Date())
            }

            calendar.time = date
            calendar.add(Calendar.DAY_OF_YEAR, intervalDays)
            dateFormat.format(calendar.time)
        } catch (e: Exception) {
            dateFormat.format(Date())
        }
    }

    fun getDayOfMonth(date: String): String {
        return try {
            val calendar = Calendar.getInstance()
            calendar.time = dateFormat.parse(date)!!
            calendar.get(Calendar.DAY_OF_MONTH).toString()
        } catch (e: Exception) {
            ""
        }
    }

    fun getMonthDayString(date: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outputFormat = SimpleDateFormat("dd MMMM", Locale("ru", "RU"))
            val dateObj = inputFormat.parse(date)!!
            outputFormat.format(dateObj)
        } catch (e: Exception) {
            "Ошибка даты"
        }
    }

    fun getCurrentMonthDates(): List<String> {
        val today = Calendar.getInstance()
        val firstDayOfMonth = today.clone() as Calendar
        firstDayOfMonth.set(Calendar.DAY_OF_MONTH, 1)

        val dates = mutableListOf<String>()
        val current = firstDayOfMonth.clone() as Calendar
        val monthFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        while (current.get(Calendar.MONTH) == today.get(Calendar.MONTH) && current.get(Calendar.YEAR) == today.get(Calendar.YEAR)) {
            dates.add(monthFormat.format(current.time))
            current.add(Calendar.DAY_OF_MONTH, 1)
        }
        return dates
    }
}

object PlantRepository {
    private const val PREFS_NAME = "sproutly_prefs"
    private const val PLANTS_KEY = "plants_list_json"
    private val gson = Gson()

    val initialPlants: List<PlantModel> = listOf(
        PlantModel(
            id = 1,
            title = "фикус на балконе",
            scientificName = "Ficus Benjamina",
            imageRes = R.drawable.ficus,
            wateringDays = 7,
            wateringInfo = "Фикус требует умеренного полива. Летом - обильный, но дайте верхнему слою почвы просохнуть между поливами. Зимой полив сокращается.",
            lightInfo = "Предпочитает яркий, но рассеянный свет. Прямое солнце может обжечь листья. Отлично себя чувствует на восточных и западных окнах.",
            lastWateredDate = "2025-12-10"
        ),
        PlantModel(
            id = 2,
            title = "Гардения жасмин",
            scientificName = "Gardenia jasminoides",
            imageRes = R.drawable.jasnib,
            wateringDays = 10,
            wateringInfo = "Почва в горшке с гарденией жасминовидной должна постоянно оставаться чуть влажной. Влага не должна застаиваться у его корней.",
            lightInfo = "Многолетний цветок предпочтет яркое, но рассеянное освещение, нуждается в защите от прямых солнечных лучей. Зимой желательно обеспечить растению максимально длинный световой день.",
            lastWateredDate = "2025-12-11"
        ),
        PlantModel(
            id = 3,
            title = "суккулент федя",
            scientificName = "Echeveria 'Fedya'",
            wateringDays = 14,
            imageRes = R.drawable.fedya,
            wateringInfo = "Поливайте только после полного просыхания почвы. Зимой полив минимальный, чтобы не вызвать загнивание корней. Лучше недолить, чем перелить.",
            lightInfo = "Требует максимально яркого света, включая прямые солнечные лучи. При недостатке света вытягивается и теряет форму.",
            lastWateredDate = "2025-12-10"
        ),
        PlantModel(
            id = 4,
            title = "фикус в зале",
            scientificName = "Ficus Lyrata 'Bambino'",
            imageRes = R.drawable.ficushome,
            wateringDays = 7,
            wateringInfo = "Дайте почве просохнуть на 2-3 см между поливами. Зимой поливайте реже. Используйте теплую отстоянную воду.",
            lightInfo = "Предпочитает яркий, непрямой свет. Может переносить немного прямого утреннего солнца. Поворачивайте его раз в неделю для равномерного роста.",
            lastWateredDate = "2025-12-18"
        )
    )

    fun loadPlants(context: Context): List<PlantModel> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(PLANTS_KEY, null)
        return if (json != null) {
            val type = object : TypeToken<List<PlantModel>>() {}.type
            try {
                gson.fromJson(json, type) ?: initialPlants
            } catch (e: Exception) {
                initialPlants
            }
        } else {
            initialPlants
        }
    }

    fun savePlants(context: Context, plants: List<PlantModel>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = gson.toJson(plants)
        prefs.edit().putString(PLANTS_KEY, json).apply()
    }

    fun getPlantById(id: Int, currentPlants: List<PlantModel>): PlantModel? {
        return currentPlants.find { it.id == id }
    }
}

// 2. КАСТОМНЫЕ ФОРМЫ (
class BottomWaveCutShape(private val waveHeight: Float = 50f) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path().apply {
            val width = size.width
            val height = size.height
            val wavePx = with(density) { waveHeight.dp.toPx() }

            moveTo(0f, 0f)
            lineTo(width, 0f)
            lineTo(width, height - wavePx)

            cubicTo(
                x1 = width * 0.75f, y1 = height - wavePx,
                x2 = width * 0.65f, y2 = height,
                x3 = width / 2f, y3 = height
            )

            cubicTo(
                x1 = width * 0.35f, y1 = height,
                x2 = width * 0.25f, y2 = height - wavePx,
                x3 = 0f, y3 = height - wavePx
            )

            lineTo(0f, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

class CircleWaveShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path().apply {
            val width = size.width
            val height = size.height
            val arcHeight = height * 0.4f

            moveTo(0f, 0f)
            lineTo(0f, height)

            quadraticBezierTo(width / 2f, height - arcHeight, width, height)

            lineTo(width, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

// 3. НАВИГАЦИЯ
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun PlantsApp() {
    val context = LocalContext.current
    val navController = rememberAnimatedNavController()

    val initialPlants = remember { PlantRepository.loadPlants(context) }
    var plantsState by remember { mutableStateOf(initialPlants) }

    LaunchedEffect(plantsState) {
        PlantRepository.savePlants(context, plantsState)
    }

    val onPlantUpdate: (Int, String, String) -> Unit = { id, newWatering, newLight ->
        plantsState = plantsState.map {
            if (it.id == id) {
                it.copy(wateringInfo = newWatering, lightInfo = newLight)
            } else {
                it
            }
        }
    }

    val onPlantNameUpdate: (Int, String) -> Unit = { id, newName ->
        plantsState = plantsState.map {
            if (it.id == id) {
                it.copy(title = newName)
            } else {
                it
            }
        }
    }

    val onPlantDelete: (Int) -> Unit = { id ->
        plantsState = plantsState.filter { it.id != id }
        navController.popBackStack()
    }

    val onPlantWatered: (Int) -> Unit = { id ->
        val today = DateUtils.dateFormat.format(Date())
        plantsState = plantsState.map {
            if (it.id == id) {
                it.copy(lastWateredDate = today)
            } else {
                it
            }
        }
    }

    val onNavigateHome: () -> Unit = { navController.popBackStack("home", inclusive = false) }
    val onNavigateCalendar: () -> Unit = { navController.navigate("calendar") }
    val onNavigateInfo: () -> Unit = { navController.navigate("info") }

    AnimatedNavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable(
            "home",
            enterTransition = { slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) }
        ) {
            PlantsHomeScreen(
                plants = plantsState,
                onPlantClick = { clickedPlant ->
                    navController.navigate("detail/${clickedPlant.id}")
                },
                onPlantAction = { plant, action ->
                    when (action) {
                        is PlantAction.EditName -> onPlantNameUpdate(plant.id, action.newName)
                        is PlantAction.Delete -> onPlantDelete(plant.id)
                        is PlantAction.EditDescription -> navController.navigate("detail/${plant.id}")
                    }
                },
                onPlantWatered = onPlantWatered,
                onNavigateCalendar = onNavigateCalendar,
                onNavigateHome = onNavigateHome,
                onNavigateInfo = onNavigateInfo
            )
        }
        composable(
            "detail/{plantId}",
            arguments = listOf(navArgument("plantId") { type = NavType.IntType }),
            enterTransition = { slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) }
        ) { backStackEntry ->
            val plantId = backStackEntry.arguments?.getInt("plantId")
            val selectedPlant = plantId?.let { PlantRepository.getPlantById(it, plantsState) }

            if (selectedPlant != null) {
                PlantDetailScreen(
                    plant = selectedPlant,
                    onBackClick = { navController.popBackStack() },
                    onPlantUpdate = onPlantUpdate,
                    onPlantDelete = onPlantDelete
                )
            } else {
                navController.popBackStack()
            }
        }
        composable(
            "calendar",
            enterTransition = { slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) }
        ) {
            CalendarScreen(
                plants = plantsState,
                onWatered = onPlantWatered,
                onNavigateHome = onNavigateHome,
                onNavigateInfo = onNavigateInfo
            )
        }
        composable(
            "info",
            enterTransition = { slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
            exitTransition = { slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) }
        ) {
            InfoScreen(onNavigateHome = onNavigateHome, onNavigateCalendar = onNavigateCalendar, onNavigateInfo = onNavigateInfo)
        }
    }
}

@Composable
fun PlantsHomeScreen(
    modifier: Modifier = Modifier,
    plants: List<PlantModel>,
    onPlantClick: (PlantModel) -> Unit,
    onPlantAction: (PlantModel, PlantAction) -> Unit,
    onPlantWatered: (Int) -> Unit,
    onNavigateCalendar: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateInfo: () -> Unit
) {
    var isEditMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredPlants = remember(plants, searchQuery) {
        if (searchQuery.isBlank()) {
            plants
        } else {
            plants.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                        it.scientificName.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = { SproutlyTopBar() },
        bottomBar = { SproutlyBottomBar(currentRoute = "home", onNavigateCalendar = onNavigateCalendar, onNavigateHome = onNavigateHome, onNavigateInfo = onNavigateInfo) }
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            SearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it }
            )
            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Мои растения (${filteredPlants.size})",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0F2F1E)
                    )
                )
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = if (isEditMode) "Выйти из режима редактирования" else "Войти в режим редактирования",
                    tint = if (isEditMode) Color(0xFFD45B5B) else Color(0xFF5BAFD4),
                    modifier = Modifier
                        .size(28.dp)
                        .clickable { isEditMode = !isEditMode }
                )
            }
            Spacer(Modifier.height(16.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredPlants, key = { it.id }) { plant ->
                    PlantCardWithWave(
                        plant = plant,
                        isEditMode = isEditMode,
                        onPlantClick = {
                            if (!isEditMode) onPlantClick(plant)
                        },
                        onPlantAction = onPlantAction,
                        onWatered = onPlantWatered
                    )
                }
            }
        }
    }
}

@Composable
fun PlantDetailScreen(
    plant: PlantModel,
    onBackClick: () -> Unit,
    onPlantUpdate: (Int, String, String) -> Unit,
    onPlantDelete: (Int) -> Unit
) {
    var isDetailEditMode by remember { mutableStateOf(false) }
    var tempWateringInfo by remember { mutableStateOf(plant.wateringInfo) }
    var tempLightInfo by remember { mutableStateOf(plant.lightInfo) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(plant.wateringInfo, plant.lightInfo) {
        tempWateringInfo = plant.wateringInfo
        tempLightInfo = plant.lightInfo
    }

    val handleSave = {
        onPlantUpdate(plant.id, tempWateringInfo, tempLightInfo)
        isDetailEditMode = false
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Подтверждение удаления", color = Color.Red) },
            text = { Text("Вы уверены, что хотите удалить растение '${plant.title}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        onPlantDelete(plant.id)
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Отмена") }
            }
        )
    }

    Scaffold(
        topBar = {
            DetailTopBar(
                plantName = plant.title,
                isEditMode = isDetailEditMode,
                onBackClick = onBackClick,
                onEditClick = {
                    if (isDetailEditMode) { handleSave() } else { isDetailEditMode = true }
                },
                onDeleteClick = { showDeleteDialog = true }
            )
        },
        bottomBar = { SproutlyBottomBar(onNavigateHome = onBackClick) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .background(Color.White)
        ) {
            DetailHeader(plant = plant)
            DetailContent(
                isEditMode = isDetailEditMode,
                tempWateringInfo = tempWateringInfo,
                onWateringChange = { tempWateringInfo = it },
                tempLightInfo = tempLightInfo,
                onLightChange = { tempLightInfo = it },
                plant = plant
            )
        }
    }
}

@Composable
fun CalendarScreen(
    plants: List<PlantModel>,
    onWatered: (Int) -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateInfo: () -> Unit
) {
    val darkGreenText = Color(0xFF0F2F1E)
    val waterDropColor = Color(0xFF5BAFD4)
    val fertilizerColor = Color(0xFFF7BD69)
    val repottingColor = Color(0xFF8B4513)

    val allEvents = remember(plants) {
        val events = mutableListOf<PlantScheduleEvent>()
        val calendar = Calendar.getInstance()
        val today = DateUtils.dateFormat.format(calendar.time)

        val futureDateLimit = calendar.apply { add(Calendar.MONTH, 3) }
        val limitDateString = DateUtils.dateFormat.format(futureDateLimit.time)

        for (plant in plants) {
            var nextWateringDate = plant.lastWateredDate

            var safetyCounter = 0
            while (safetyCounter < 1000) {
                val nextDate = DateUtils.calculateNextWateringDate(nextWateringDate, plant.wateringDays)
                nextWateringDate = nextDate

                if (nextDate > limitDateString) break

                if (nextDate >= today) {
                    events.add(PlantScheduleEvent(nextDate, plant.title, EventType.WATERING))

                    if (plant.title.contains("Гардения", ignoreCase = true)) {
                        val fertilizerDate = DateUtils.calculateNextWateringDate(nextDate, 5)
                        if (fertilizerDate < limitDateString) {
                            events.add(PlantScheduleEvent(fertilizerDate, plant.title, EventType.FERTILIZING))
                        }
                    }
                }

                if (plant.wateringDays == 0 && nextDate == nextWateringDate) break

                safetyCounter++
            }
        }

        events.add(PlantScheduleEvent("2025-12-26", "суккулент федя", EventType.REPOTTING))

        events.sortedBy { it.date }.distinctBy { it.date + it.plantTitle + it.type }
    }

    Scaffold(
        topBar = { CalendarHeader(darkGreenText) },
        bottomBar = { SproutlyBottomBar(currentRoute = "calendar", onNavigateHome = onNavigateHome, onNavigateInfo = onNavigateInfo) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .background(Color.White)
                .padding(top = 0.dp, bottom = 32.dp)
        ) {
            CalendarGrid(allEvents, darkGreenText, waterDropColor, fertilizerColor, onWatered, plants)
            Spacer(Modifier.height(24.dp))
            EventList(allEvents, waterDropColor, fertilizerColor, repottingColor, darkGreenText)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun InfoScreen(onNavigateHome: () -> Unit, onNavigateCalendar: () -> Unit, onNavigateInfo: () -> Unit) {
    val darkGreenText = Color(0xFF0F2F1E)
    val lightGreen = Color(0xFFE5F3EC)

    Scaffold(
        topBar = { InfoTopBar(darkGreenText) },
        bottomBar = { SproutlyBottomBar(currentRoute = "info", onNavigateHome = onNavigateHome, onNavigateCalendar = onNavigateCalendar, onNavigateInfo = onNavigateInfo) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            InfoScreenContent(darkGreenText, lightGreen)
        }
    }
}


@Composable
fun InfoTopBar(darkGreenText: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 16.dp, start = 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = "Menu",
            tint = darkGreenText,
            modifier = Modifier
                .size(28.dp)
                .clickable { /* Open menu */ }
        )
        Spacer(Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Справочник растений",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Normal,
                    color = darkGreenText
                )
            )
            Text(
                text = "Sproutly",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF8AB9A4)
                )
            )
        }

        // Иконка Камеры/Фото
        Icon(
            imageVector = Icons.Default.CameraAlt,
            contentDescription = "Поиск по фото",
            tint = darkGreenText,
            modifier = Modifier
                .size(28.dp)
                .clickable { /* Open camera */ }
        )
    }
}

@Composable
fun InfoScreenContent(darkGreenText: Color, lightGreen: Color) {

    val categories = listOf(
        PlantCategory("Суккуленты", R.drawable.ic_succulents_placeholder, "succulents"),
        PlantCategory("Декоративно-лиственные", R.drawable.ic_decor_leaf_placeholder, "decor_leaf"),
        PlantCategory("Цветущие", R.drawable.ic_flowering_placeholder, "flowering"),
        PlantCategory("Кактусы", R.drawable.ic_cactus_placeholder, "cacti"),
    )

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchField(
            query = "",
            onQueryChange = {},
            modifier = Modifier.weight(1f).height(48.dp)
        )
    }

    Spacer(Modifier.height(24.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        CategoryToggle(
            text = "Все растения",
            isSelected = true,
            lightGreen = lightGreen,
            darkGreenText = darkGreenText,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(16.dp))
        CategoryToggle(
            text = "Мои растения",
            isSelected = false,
            lightGreen = lightGreen,
            darkGreenText = darkGreenText,
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(Modifier.height(32.dp))

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(categories) { category ->
            CategoryCard(category = category, darkGreenText = darkGreenText)
        }
    }
}

@Composable
fun CategoryToggle(
    text: String,
    isSelected: Boolean,
    lightGreen: Color,
    darkGreenText: Color,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (isSelected) lightGreen.copy(alpha = 0.8f) else Color.Transparent
    val textColor = if (isSelected) darkGreenText else darkGreenText.copy(alpha = 0.6f)
    val borderColor = if (isSelected) Color.Transparent else darkGreenText.copy(alpha = 0.3f)

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable { /* Handle selection */ },
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = textColor, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
fun CategoryCard(category: PlantCategory, darkGreenText: Color) {
    val cardColor = Color(0xFFE5F3EC).copy(alpha = 0.8f)

    val painter = painterResource(id = category.iconRes)

    Column(
        modifier = Modifier
            .height(180.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(cardColor)
            .clickable { /* Navigate to category */ }
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painter,
                contentDescription = category.name,
                modifier = Modifier.size(60.dp),
                contentScale = ContentScale.Fit
            )
        }

        Text(
            text = category.name,
            fontWeight = FontWeight.Medium,
            color = darkGreenText,
            fontSize = 16.sp
        )
    }
}


// 5. НИЖНЯЯ ПАНЕЛЬ И ЗАГОЛОВКИ

@Composable
fun SproutlyBottomBar(
    currentRoute: String = "home",
    onNavigateHome: () -> Unit = {},
    onNavigateCalendar: () -> Unit = {},
    onNavigateInfo: () -> Unit = {}
) {
    val selectedColor = Color(0xFFEFF6F3)
    val unselectedColor = Color(0xFFC7E0D3).copy(alpha = 0.6f)
    val barBackground = Color(0xFF8AB9A4)
    val indicatorColor = Color(0xFF0F2F1E)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(barBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.Top
        ) {
            BottomBarItem(
                route = "info",
                currentRoute = currentRoute,
                icon = painterResource(id = R.drawable.ic_sprout),
                label = "Справочник",
                selectedColor = selectedColor,
                unselectedColor = unselectedColor,
                indicatorColor = indicatorColor,
                onClick = onNavigateInfo
            )

            BottomBarItem(
                route = "home",
                currentRoute = currentRoute,
                icon = Icons.Default.Home,
                label = "Растения",
                selectedColor = selectedColor,
                unselectedColor = unselectedColor,
                indicatorColor = indicatorColor,
                onClick = onNavigateHome
            )

            BottomBarItem(
                route = "calendar",
                currentRoute = currentRoute,
                icon = Icons.Default.Event,
                label = "Календарь",
                selectedColor = selectedColor,
                unselectedColor = unselectedColor,
                indicatorColor = indicatorColor,
                onClick = onNavigateCalendar
            )
        }
    }
}

@Composable
fun BottomBarItem(
    route: String,
    currentRoute: String,
    icon: Any,
    label: String,
    selectedColor: Color,
    unselectedColor: Color,
    indicatorColor: Color,
    onClick: () -> Unit
) {
    val isSelected = route == currentRoute
    val tintColor = if (isSelected) selectedColor else unselectedColor

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .height(56.dp)
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        when (icon) {
            is ImageVector -> Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tintColor,
                modifier = Modifier.size(28.dp)
            )
            is androidx.compose.ui.graphics.painter.Painter -> Image(
                painter = icon,
                contentDescription = label,
                colorFilter = ColorFilter.tint(tintColor),
                modifier = Modifier.size(28.dp)
            )
        }

        Text(
            text = label,
            fontSize = 10.sp,
            color = tintColor.copy(alpha = if (isSelected) 1f else 0.8f),
            fontWeight = FontWeight.SemiBold
        )

        Box(
            modifier = Modifier
                .width(40.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                .background(if (isSelected) indicatorColor else Color.Transparent)
        )
    }
}

@Composable
fun SproutlyTopBar() {
    val darkGreenText = Color(0xFF0F2F1E)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 16.dp, start = 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = "menu",
            tint = darkGreenText,
            modifier = Modifier.size(28.dp)
        )

        Text(
            text = "Sproutly",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                color = darkGreenText
            )
        )

        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Добавить",
            tint = darkGreenText,
            modifier = Modifier.size(28.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lightGreen = Color(0xFFEFF6F3)
    val darkGreenText = Color(0xFF0F2F1E)

    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text("Поиск", color = darkGreenText.copy(alpha = 0.6f)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = darkGreenText
            )
        },
        shape = RoundedCornerShape(24.dp),
        colors = TextFieldDefaults.colors(
            unfocusedContainerColor = lightGreen,
            focusedContainerColor = lightGreen,
            cursorColor = darkGreenText,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        )
    )
}


// 6. КАРТОЧКА РАСТЕНИЯ
@Composable
fun PlantCardWithWave(
    plant: PlantModel,
    isEditMode: Boolean,
    onPlantClick: () -> Unit,
    onPlantAction: (PlantModel, PlantAction) -> Unit,
    onWatered: (Int) -> Unit
) {

    val cardBackgroundColor = Color(0xFF8DBDA9)
    val waveAccentColor = Color.White
    val waterDropColor = Color(0xFF5BAFD4)
    val borderColor = Color(0x20000000)
    val darkGreenText = Color(0xFF0F2F1E)

    val today = remember { DateUtils.dateFormat.format(Date()) }
    val isWateredToday = plant.lastWateredDate == today

    var showActionDialog by remember { mutableStateOf(false) }

    if (showActionDialog) {
        PlantActionDialog(
            plant = plant,
            onDismiss = { showActionDialog = false },
            onAction = { action ->
                onPlantAction(plant, action)
                showActionDialog = false
            }
        )
    }

    Box(
        modifier = Modifier
            .height(220.dp)
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Color(0x30000000),
                spotColor = Color(0x30000000)
            )
            .border(
                width = 1.5.dp,
                color = borderColor,
                shape = RoundedCornerShape(20.dp)
            )
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = !isEditMode, onClick = onPlantClick)
            .background(cardBackgroundColor)
            .drawBehind {
                drawRect(
                    color = waveAccentColor,
                    topLeft = Offset(0f, size.height * 0.4f),
                    size = Size(size.width, size.height * 0.6f)
                )

                val waveHeight = size.height * 0.4f
                val waveAmplitude = 12f
                val waveFrequency = 1.5
                val waveLength = size.width / waveFrequency

                val wavePath = Path().apply {
                    moveTo(0f, waveHeight)

                    for (x in 0..size.width.toInt() step 5) {
                        val xFloat = x.toFloat()
                        val y = waveHeight + waveAmplitude * cos(
                            xFloat * 2 * PI / waveLength
                        ).toFloat()

                        if (x == 0) {
                            moveTo(xFloat, y)
                        } else {
                            lineTo(xFloat, y)
                        }
                    }

                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }

                drawPath(
                    path = wavePath,
                    color = waveAccentColor,
                    style = Fill
                )
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 8.dp, bottom = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = plant.imageRes),
                    contentDescription = plant.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentScale = ContentScale.Fit
                )

                if (isEditMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 10.dp, y = (-10).dp)
                            .size(36.dp)
                            .clip(RoundedCornerShape(50))
                            .background(waveAccentColor)
                            .shadow(2.dp, RoundedCornerShape(50))
                            .clickable { showActionDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Действия",
                            tint = darkGreenText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = plant.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        color = darkGreenText
                    )
                    Spacer(Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(50))
                            .background(waveAccentColor)
                            .clickable(onClick = { onWatered(plant.id) }),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = "Полив",
                            tint = if (isWateredToday) {
                                waterDropColor
                            } else {
                                waterDropColor.copy(alpha = 0.3f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

// 7. ДИАЛОГИ
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantActionDialog(
    plant: PlantModel,
    onDismiss: () -> Unit,
    onAction: (PlantAction) -> Unit
) {
    var newName by remember { mutableStateOf(plant.title) }
    val darkGreenText = Color(0xFF0F2F1E)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Действия с растением", fontWeight = FontWeight.Bold, color = darkGreenText) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Новое название") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF5BAFD4)
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (newName.isNotBlank() && newName != plant.title) {
                                onAction(PlantAction.EditName(newName))
                            } else {
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5BAFD4))
                    ) {
                        Text("Сохранить")
                    }
                }

                Divider(Modifier.padding(vertical = 12.dp))

                DialogActionItem(
                    text = "Изменить описание",
                    icon = Icons.Default.Description,
                    iconTint = Color(0xFF5BAFD4),
                    onClick = { onAction(PlantAction.EditDescription) }
                )

                DialogActionItem(
                    text = "Удалить растение",
                    icon = Icons.Default.Delete,
                    iconTint = Color.Red,
                    onClick = { onAction(PlantAction.Delete) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = darkGreenText)
            }
        }
    )
}

@Composable
fun DialogActionItem(
    text: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Text(text = text, style = MaterialTheme.typography.bodyLarge.copy(color = Color(0xFF0F2F1E)))
    }
}

// 8. ЭКРАН ДЕТАЛЕЙ
@Composable
fun DetailTopBar(
    plantName: String,
    isEditMode: Boolean,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val darkGreenText = Color(0xFF0F2F1E)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.ArrowBack,
            contentDescription = "Назад",
            tint = darkGreenText,
            modifier = Modifier
                .size(28.dp)
                .clickable(onClick = onBackClick)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = plantName,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                color = darkGreenText
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = "Удалить растение",
            tint = Color.Red.copy(alpha = 0.8f),
            modifier = Modifier
                .size(28.dp)
                .clickable(onClick = onDeleteClick)
        )

        Spacer(Modifier.width(16.dp))

        Icon(
            imageVector = if (isEditMode) Icons.Default.Done else Icons.Default.Edit,
            contentDescription = if (isEditMode) "Сохранить" else "Редактировать",
            tint = if (isEditMode) Color(0xFF5BAFD4) else darkGreenText,
            modifier = Modifier
                .size(28.dp)
                .clickable(onClick = onEditClick)
        )
    }
}

@Composable
fun DetailHeader(plant: PlantModel) {
    val darkGreenBg = Color(0xFF8AB9A4)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp)
            .background(Color.White)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.TopCenter)
                .clip(CircleWaveShape())
                .background(darkGreenBg)
        )

        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.Center)
                .offset(y = 20.dp)
                .shadow(
                    elevation = 4.dp,
                    shape = RoundedCornerShape(percent = 50),
                    ambientColor = Color(0x30000000),
                    spotColor = Color(0x30000000)
                )
                .background(Color.White)
                .clip(RoundedCornerShape(percent = 50)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = plant.imageRes),
                contentDescription = plant.title,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailContent(
    plant: PlantModel,
    isEditMode: Boolean,
    tempWateringInfo: String,
    onWateringChange: (String) -> Unit,
    tempLightInfo: String,
    onLightChange: (String) -> Unit
) {
    val darkGreenText = Color(0xFF0F2F1E)
    val lightGreenBg = Color(0xFFE5F3EC)
    val waterDropColor = Color(0xFF5BAFD4)
    val sunColor = Color(0xFFF7BD69)

    val nextWateringDate = DateUtils.calculateNextWateringDate(plant.lastWateredDate, plant.wateringDays)
    val nextWateringDays = remember(nextWateringDate) {
        val todayCalendar = Calendar.getInstance()
        val nextCalendar = Calendar.getInstance()
        try {
            nextCalendar.time = DateUtils.dateFormat.parse(nextWateringDate)!!
            val diff = nextCalendar.timeInMillis - todayCalendar.timeInMillis
            (diff / (24 * 60 * 60 * 1000)).toInt() + 1
        } catch (e: Exception) {
            -1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .offset(y = (-100).dp)
            .padding(horizontal = 24.dp)
    ) {

        Text(
            text = plant.scientificName,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = darkGreenText
            ),
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(lightGreenBg)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val nextText = when {
                nextWateringDays == 0 -> "Полив сегодня!"
                nextWateringDays == 1 -> "Полив завтра!"
                nextWateringDays > 1 -> "Полив запланирован через $nextWateringDays дня"
                else -> "Требуется полив!"
            }
            Text(
                text = nextText,
                style = MaterialTheme.typography.bodyLarge.copy(color = darkGreenText)
            )
            Icon(
                imageVector = Icons.Default.CalendarToday,
                contentDescription = null,
                tint = waterDropColor,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(Modifier.height(32.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.WaterDrop,
                contentDescription = "Вода",
                tint = waterDropColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(8.dp))
            Divider(Modifier.weight(1f), color = darkGreenText.copy(alpha = 0.3f))
        }

        if (isEditMode) {
            OutlinedTextField(
                value = tempWateringInfo,
                onValueChange = onWateringChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Информация о поливе") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = waterDropColor,
                    unfocusedBorderColor = waterDropColor.copy(alpha = 0.5f)
                )
            )
        } else {
            Text(
                text = plant.wateringInfo,
                style = MaterialTheme.typography.bodyMedium.copy(color = darkGreenText.copy(alpha = 0.8f))
            )
        }

        Spacer(Modifier.height(32.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.WbSunny,
                contentDescription = "Солнце",
                tint = sunColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(8.dp))
            Divider(Modifier.weight(1f), color = darkGreenText.copy(alpha = 0.3f))
        }

        if (isEditMode) {
            OutlinedTextField(
                value = tempLightInfo,
                onValueChange = onLightChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Информация об освещении") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = sunColor,
                    unfocusedBorderColor = sunColor.copy(alpha = 0.5f)
                )
            )
        } else {
            Text(
                text = plant.lightInfo,
                style = MaterialTheme.typography.bodyMedium.copy(color = darkGreenText.copy(alpha = 0.8f))
            )
        }

        Spacer(Modifier.height(32.dp))
    }
}

// 9. КАЛЕНДАРЬ
@Composable
fun CalendarHeader(darkGreenText: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BottomWaveCutShape(waveHeight = 40f))
            .background(Color(0xFF8AB9A4))
            .height(180.dp)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Text(
            text = "Календарь полива",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                color = darkGreenText
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
        )
    }
}

@Composable
fun CalendarGrid(
    events: List<PlantScheduleEvent>,
    darkGreenText: Color,
    waterDropColor: Color,
    fertilizerColor: Color,
    onWatered: (Int) -> Unit,
    plants: List<PlantModel>
) {
    val currentMonthDates = remember { DateUtils.getCurrentMonthDates() }
    val today = remember { DateUtils.dateFormat.format(Date()) }

    val eventsByDate = remember(events) { events.groupBy { it.date } }

    val firstDayOfMonth = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }

    val dayOfWeek = firstDayOfMonth.get(Calendar.DAY_OF_WEEK)
    val startDayOffset = (dayOfWeek - Calendar.MONDAY + 7) % 7

    val daysOfWeek = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    Column(
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            daysOfWeek.forEach { day ->
                DayHeader(
                    day = day,
                    darkGreenText = darkGreenText,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
            userScrollEnabled = false
        ) {
            items(startDayOffset) { Spacer(Modifier.aspectRatio(1f)) }

            items(currentMonthDates) { dateString ->
                val dayOfMonth = DateUtils.getDayOfMonth(dateString)
                val isToday = dateString == today
                val eventsForDay = eventsByDate[dateString] ?: emptyList()
                val hasWatering = eventsForDay.any { it.type == EventType.WATERING }
                val hasFertilizing = eventsForDay.any { it.type == EventType.FERTILIZING }
                val hasRepotting = eventsForDay.any { it.type == EventType.REPOTTING }


                val plantToWater = eventsForDay.firstOrNull { it.type == EventType.WATERING }?.let { event ->
                    plants.firstOrNull { it.title == event.plantTitle }
                }

                CalendarDayCell(
                    day = dayOfMonth,
                    isToday = isToday,
                    hasWatering = hasWatering,
                    hasFertilizing = hasFertilizing,
                    hasRepotting = hasRepotting,
                    darkGreenText = darkGreenText,
                    waterDropColor = waterDropColor,
                    fertilizerColor = fertilizerColor,
                    onClick = {
                        if (plantToWater != null) {
                            onWatered(plantToWater.id)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun DayHeader(day: String, darkGreenText: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .background(Color(0xFFE5F3EC))
            .border(0.5.dp, Color.White),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day,
            color = darkGreenText,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp
        )
    }
}

@Composable
fun CalendarDayCell(
    day: String,
    isToday: Boolean,
    hasWatering: Boolean,
    hasFertilizing: Boolean,
    hasRepotting: Boolean,
    darkGreenText: Color,
    waterDropColor: Color,
    fertilizerColor: Color,
    onClick: () -> Unit
) {
    val baseColor = if (isToday) Color(0xFFD4EAD7) else Color.White
    val borderColor = if (isToday) Color(0xFF8AB9A4) else Color(0xFFE0E0E0)

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(baseColor)
            .border(0.5.dp, borderColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = day,
                color = darkGreenText,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp
            )
            Spacer(Modifier.height(4.dp))
            Row {
                if (hasWatering) {
                    Icon(
                        imageVector = Icons.Default.WaterDrop,
                        contentDescription = "Полив",
                        tint = waterDropColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (hasFertilizing) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Grass,
                        contentDescription = "Удобрение",
                        tint = fertilizerColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (hasRepotting) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Spa,
                        contentDescription = "Пересадка",
                        tint = Color(0xFF8B4513),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EventList(
    events: List<PlantScheduleEvent>,
    waterDropColor: Color,
    fertilizerColor: Color,
    repottingColor: Color,
    darkGreenText: Color
) {
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        val todayDateString = DateUtils.dateFormat.format(Date())
        val upcomingEvents = events.filter { it.date >= todayDateString }
            .groupBy { it.type }

        if (upcomingEvents.containsKey(EventType.WATERING)) {
            EventListHeader(Icons.Default.WaterDrop, waterDropColor, "Полив", darkGreenText)
            upcomingEvents[EventType.WATERING]?.sortedBy { it.date }?.forEach { event ->
                EventListItem(
                    date = event.date,
                    plantTitle = event.plantTitle,
                    typeLabel = "Полив",
                    icon = Icons.Default.WaterDrop,
                    iconColor = waterDropColor,
                    darkGreenText = darkGreenText
                )
            }
        }

        if (upcomingEvents.containsKey(EventType.FERTILIZING)) {
            EventListHeader(Icons.Default.Grass, fertilizerColor, "Удобрение", darkGreenText)
            upcomingEvents[EventType.FERTILIZING]?.sortedBy { it.date }?.forEach { event ->
                EventListItem(
                    date = event.date,
                    plantTitle = event.plantTitle,
                    typeLabel = "Удобрение",
                    icon = Icons.Default.Grass,
                    iconColor = fertilizerColor,
                    darkGreenText = darkGreenText
                )
            }
        }

        if (upcomingEvents.containsKey(EventType.REPOTTING)) {
            EventListHeader(Icons.Default.Spa, repottingColor, "Пересадка", darkGreenText)
            upcomingEvents[EventType.REPOTTING]?.sortedBy { it.date }?.forEach { event ->
                EventListItem(
                    date = event.date,
                    plantTitle = event.plantTitle,
                    typeLabel = "Пересадка",
                    icon = Icons.Default.Spa,
                    iconColor = repottingColor,
                    darkGreenText = darkGreenText
                )
            }
        }
    }
}

@Composable
fun EventListHeader(icon: ImageVector, color: Color, label: String, darkGreenText: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = darkGreenText
        )
    }
}

@Composable
fun EventListItem(
    date: String,
    plantTitle: String,
    typeLabel: String,
    icon: ImageVector,
    iconColor: Color,
    darkGreenText: Color
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${DateUtils.getMonthDayString(date)}:",
                fontWeight = FontWeight.SemiBold,
                color = darkGreenText,
                fontSize = 16.sp
            )
            Spacer(Modifier.width(4.dp))
            val actionText = when (typeLabel) {
                "Полив" -> "полить"
                "Удобрение" -> "добавить удобрения в"
                "Пересадка" -> "пересадить"
                else -> ""
            }
            Text(
                text = "$actionText $plantTitle",
                color = darkGreenText.copy(alpha = 0.8f),
                fontSize = 16.sp
            )
        }
        Divider(color = darkGreenText.copy(alpha = 0.1f), thickness = 1.dp, modifier = Modifier.padding(vertical = 4.dp))
    }
}