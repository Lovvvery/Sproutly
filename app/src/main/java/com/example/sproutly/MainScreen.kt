package com.example.sproutly

import android.content.Context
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
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlin.math.cos
import kotlin.math.PI
import kotlin.math.sin

data class PlantModel(
    val id: Int,
    var title: String,
    val scientificName: String,
    val imageRes: Int,
    var wateringDays: Int,
    var wateringInfo: String,
    var lightInfo: String
)

sealed class PlantAction {
    data class EditName(val newName: String) : PlantAction()
    object Delete : PlantAction()
    object EditDescription : PlantAction()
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
            wateringDays = 2,
            wateringInfo = "Фикус требует умеренного полива. Летом - обильный, но дайте верхнему слою почвы просохнуть между поливами. Зимой полив сокращается.",
            lightInfo = "Предпочитает яркий, но рассеянный свет. Прямое солнце может обжечь листья. Отлично себя чувствует на восточных и западных окнах."
        ),
        PlantModel(
            id = 2,
            title = "Гардения жасмин",
            scientificName = "Gardenia jasminoides",
            imageRes = R.drawable.jasnib,
            wateringDays = 3,
            wateringInfo = "Почва в горшке с гарденией жасминовидной должна постоянно оставаться чуть влажной. Влага не должна застаиваться у его корней.",
            lightInfo = "Многолетний цветок предпочтет яркое, но рассеянное освещение, нуждается в защите от прямых солнечных лучей. Зимой желательно обеспечить растению максимально длинный световой день."
        ),
        PlantModel(
            id = 3,
            title = "суккулент федя",
            scientificName = "Echeveria 'Fedya'",
            imageRes = R.drawable.fedya,
            wateringDays = 14,
            wateringInfo = "Поливайте только после полного просыхания почвы. Зимой полив минимальный, чтобы не вызвать загнивание корней. Лучше недолить, чем перелить.",
            lightInfo = "Требует максимально яркого света, включая прямые солнечные лучи. При недостатке света вытягивается и теряет форму."
        ),
        PlantModel(
            id = 4,
            title = "фикус в зале",
            scientificName = "Ficus Lyrata 'Bambino'",
            imageRes = R.drawable.ficushome,
            wateringDays = 5,
            wateringInfo = "Дайте почве просохнуть на 2-3 см между поливами. Зимой поливайте реже. Используйте теплую отстоянную воду.",
            lightInfo = "Предпочитает яркий, непрямой свет. Может переносить немного прямого утреннего солнца. Поворачивайте его раз в неделю для равномерного роста."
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

class OutwardCurvedBottomShape(private val curveRadius: Float = 30f) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path().apply {
            val width = size.width
            val height = size.height

            val centerX = width / 2f
            val curveHeight = with(density) { curveRadius.dp.toPx() }

            val arcStart = centerX - curveHeight * 1.5f
            val arcEnd = centerX + curveHeight * 1.5f

            moveTo(0f, height)
            lineTo(0f, 0f)
            lineTo(arcStart, 0f)

            cubicTo(
                x1 = arcStart + curveHeight * 0.5f, y1 = 0f,
                x2 = centerX - curveHeight * 0.5f, y2 = -curveHeight,
                x3 = centerX, y3 = -curveHeight * 0.8f
            )

            cubicTo(
                x1 = centerX + curveHeight * 0.5f, y1 = -curveHeight,
                x2 = arcEnd - curveHeight * 0.5f, y2 = 0f,
                x3 = arcEnd, y3 = 0f
            )

            lineTo(width, 0f)
            lineTo(width, height)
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
            val circleRadius = width * 1.5f
            val circleCenterY = -height * 0.15f

            arcTo(
                rect = Rect(-circleRadius/2, circleCenterY, width + circleRadius/2, circleCenterY + circleRadius * 2),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = true
            )

            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun PlantsApp() {
    val context = LocalContext.current

    val initialPlants = remember { PlantRepository.loadPlants(context) }
    val plantsState = remember { mutableStateListOf(*initialPlants.toTypedArray()) }
    var selectedPlantId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(plantsState.toList()) {
        PlantRepository.savePlants(context, plantsState.toList())
    }

    val onPlantUpdate: (Int, String, String) -> Unit = { id, newWatering, newLight ->
        val index = plantsState.indexOfFirst { it.id == id }
        if (index != -1) {
            plantsState[index] = plantsState[index].copy(
                wateringInfo = newWatering,
                lightInfo = newLight
            )
        }
    }

    val onPlantNameUpdate: (Int, String) -> Unit = { id, newName ->
        val index = plantsState.indexOfFirst { it.id == id }
        if (index != -1) {
            plantsState[index] = plantsState[index].copy(title = newName)
        }
    }

    val onPlantDelete: (Int) -> Unit = { id ->
        plantsState.removeIf { it.id == id }
        if (selectedPlantId == id) selectedPlantId = null
    }

    when (val plantId = selectedPlantId) {
        null -> {
            PlantsHomeScreen(
                plants = plantsState,
                onPlantClick = { clickedPlant ->
                    selectedPlantId = clickedPlant.id
                },
                onPlantAction = { plant, action ->
                    when (action) {
                        is PlantAction.EditName -> onPlantNameUpdate(plant.id, action.newName)
                        is PlantAction.Delete -> onPlantDelete(plant.id)
                        is PlantAction.EditDescription -> selectedPlantId = plant.id
                    }
                }
            )
        }
        else -> {
            val selectedPlant = PlantRepository.getPlantById(plantId, plantsState)

            if (selectedPlant != null) {
                PlantDetailScreen(
                    plant = selectedPlant,
                    onBackClick = { selectedPlantId = null },
                    onPlantUpdate = onPlantUpdate,
                    onPlantDelete = onPlantDelete
                )
            } else {
                selectedPlantId = null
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
        bottomBar = { SproutlyBottomBar() }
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
fun DetailTopBar(
    plantName: String,
    isEditMode: Boolean,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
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
            tint = Color(0xFF0F2F1E),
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
                color = Color(0xFF0F2F1E)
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
            tint = if (isEditMode) Color(0xFF5BAFD4) else Color(0xFF0F2F1E),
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
            Text(
                text = "полив запланирован через ${plant.wateringDays} дня",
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

@Composable
fun PlantsHomeScreen(
    modifier: Modifier = Modifier,
    plants: List<PlantModel>,
    onPlantClick: (PlantModel) -> Unit,
    onPlantAction: (PlantModel, PlantAction) -> Unit
) {
    var isEditMode by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = { SproutlyTopBar() },
        bottomBar = { SproutlyBottomBar() }
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            SearchField()
            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Мои растения",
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

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(12.dp),
                        ambientColor = Color(0x30000000),
                        spotColor = Color(0x30000000)
                    )
                    .border(
                        width = 1.5.dp,
                        color = Color(0x20000000),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE5F3EC))
            )

            Spacer(Modifier.height(24.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(plants, key = { it.id }) { plant ->
                    PlantCardWithWave(
                        plant = plant,
                        isEditMode = isEditMode,
                        onPlantClick = {
                            if (!isEditMode) onPlantClick(plant)
                        },
                        onPlantAction = onPlantAction
                    )
                }
            }
        }
    }
}

@Composable
fun SproutlyTopBar() {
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
            tint = Color(0xFF0F2F1E),
            modifier = Modifier.size(28.dp)
        )

        Text(
            text = "Sproutly",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF0F2F1E)
            )
        )

        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Добавить",
            tint = Color(0xFF0F2F1E),
            modifier = Modifier.size(28.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchField() {
    var query by remember { mutableStateOf("") }
    val lightGreen = Color(0xFFEFF6F3)

    TextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        singleLine = true,
        placeholder = { Text("Поиск", color = Color(0x990F2F1E)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = Color(0xFF0F2F1E)
            )
        },
        shape = RoundedCornerShape(24.dp),
        colors = TextFieldDefaults.colors(
            unfocusedContainerColor = lightGreen,
            focusedContainerColor = lightGreen,
            cursorColor = Color(0xFF0F2F1E),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}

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


@Composable
fun PlantCardWithWave(
    plant: PlantModel,
    isEditMode: Boolean,
    onPlantClick: () -> Unit,
    onPlantAction: (PlantModel, PlantAction) -> Unit
) {
    val plantCardColor = Color(0xFFB2D6C7)
    val waterDropColor = Color(0xFF5BAFD4)
    val borderColor = Color(0x20000000)
    val darkGreenText = Color(0xFF0F2F1E)

    var isWatered by remember { mutableStateOf(false) }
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
            .background(Color.White)
            .drawBehind {
                drawRect(
                    color = plantCardColor,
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
                    color = plantCardColor,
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
                    .weight(6f)
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = plant.imageRes),
                    contentDescription = plant.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentScale = ContentScale.Fit
                )

                if (isEditMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 10.dp, y = (-10).dp)
                            .size(36.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .shadow(2.dp, RoundedCornerShape(50))
                            .clickable {
                                showActionDialog = true
                            },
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
                    .height(65.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                            .background(Color.White)
                            .clickable { isWatered = !isWatered },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = "Полив",
                            tint = if (isWatered) {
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

@Composable
fun SproutlyBottomBar() {
    NavigationBar(
        containerColor = Color(0xFF8AB9A4),
        modifier = Modifier
            .clip(OutwardCurvedBottomShape(curveRadius = 25f))
            .height(70.dp)
    ) {

        NavigationBarItem(
            selected = false,
            onClick = {},
            icon = {
                Icon(
                    Icons.Outlined.LocalFlorist,
                    contentDescription = "Растения",
                    modifier = Modifier.size(28.dp)
                )
            },
            colors = NavigationBarItemDefaults.colors(
                indicatorColor = Color(0xFFE5F3EC),
                selectedIconColor = Color(0xFF0F2F1E),
                unselectedIconColor = Color.White
            )
        )

        NavigationBarItem(
            selected = true,
            onClick = {},
            icon = {
                Icon(
                    Icons.Default.Home,
                    contentDescription = "Главная",
                    modifier = Modifier.size(28.dp)
                )
            },
            colors = NavigationBarItemDefaults.colors(
                indicatorColor = Color(0xFFE5F3EC),
                selectedIconColor = Color(0xFF0F2F1E),
                unselectedIconColor = Color.White
            )
        )

        NavigationBarItem(
            selected = false,
            onClick = {},
            icon = {
                Icon(
                    Icons.Default.Event,
                    contentDescription = "Календарь",
                    modifier = Modifier.size(28.dp)
                )
            },
            colors = NavigationBarItemDefaults.colors(
                indicatorColor = Color(0xFFE5F3EC),
                selectedIconColor = Color(0xFF0F2F1E),
                unselectedIconColor = Color.White
            )
        )
    }
}