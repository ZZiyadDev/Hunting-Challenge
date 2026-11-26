package com.example.huntingchallenge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.huntingchallenge.ui.theme.HuntingChallengeTheme
import kotlinx.coroutines.delay

// --- STRUCTURES DE DONNEES SIMPLES ---

enum class Difficulty(val label: String, val initialTime: Int) {
    EASY("Easy (15s)", 15),
    MEDIUM("Medium (10s)", 10),
    HARD("Hard (5s)", 5)
}

data class Target(
    val id: Int,
    val emoji: String,
    val x: Float, // position X en dp
    val y: Float, // position Y en dp
    val size: Float = 32f,
    val isHit: Boolean = false
)

enum class ShotStatus { AIMING, SHOOTING, HIT, MISS }
enum class ScreenState { SETUP, GAME }

// Liste initiale des 5 cibles (coordonnées imposées par le sujet)
fun getInitialTargets(): List<Target> = listOf(
    Target(1, "🦅", 196f, 68f),
    Target(2, "🐦", 19f, 110f),
    Target(3, "🕊️", 116f, 38f),
    Target(4, "🦆", 69f, 82f),
    Target(5, "🐇", 238f, 53f)
)

// --- ACTIVITE PRINCIPALE ---

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HuntingChallengeApp()
        }
    }
}

@Composable
fun HuntingChallengeApp() {
    // 1. ÉTATS DU PROFIL & REGLAGES
    var isDarkMode by remember { mutableStateOf(false) }
    var screenState by remember { mutableStateOf(ScreenState.SETUP) }
    var playerName by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf(Difficulty.EASY) }

    // 2. ÉTATS DE LA PARTIE EN COURS
    var currentShot by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    val collectedEmojis = remember { mutableStateListOf<String>() }
    val targets = remember { mutableStateListOf<Target>().apply { addAll(getInitialTargets()) } }

    var bowAngle by remember { mutableFloatStateOf(0f) }
    var timeRemaining by remember { mutableIntStateOf(difficulty.initialTime) }
    var shotStatus by remember { mutableStateOf(ShotStatus.AIMING) }

    var arrowX by remember { mutableFloatStateOf(140f) }
    var arrowY by remember { mutableFloatStateOf(220f) }

    var hitMessage by remember { mutableStateOf("") }
    var showResultsDialog by remember { mutableStateOf(false) }

    // Réinitialiser la partie (Play Again)
    fun resetGame() {
        targets.clear()
        targets.addAll(getInitialTargets())
        score = 0
        collectedEmojis.clear()
        currentShot = 1
        bowAngle = 0f
        arrowX = 140f
        arrowY = 220f
        timeRemaining = difficulty.initialTime
        shotStatus = ShotStatus.AIMING
        hitMessage = ""
        showResultsDialog = false
    }

    // Passer au tir suivant (Next Shot)
    fun nextShot() {
        if (currentShot < 5) {
            currentShot++
            bowAngle = 0f
            arrowX = 140f
            arrowY = 220f
            timeRemaining = difficulty.initialTime
            shotStatus = ShotStatus.AIMING
            hitMessage = ""
        } else {
            showResultsDialog = true
        }
    }

    // 3. LOGIQUE DU CHRONOMETRE (DECOMPTE)
    LaunchedEffect(shotStatus, timeRemaining) {
        if (shotStatus == ShotStatus.AIMING) {
            if (timeRemaining > 0) {
                delay(1000L)
                timeRemaining--
            } else {
                // Temps écoulé -> lancement automatique de la flèche
                shotStatus = ShotStatus.SHOOTING
            }
        }
    }

    // 4. LOGIQUE DE DEPLACEMENT DE LA FLECHE & COLLISION
    LaunchedEffect(shotStatus) {
        if (shotStatus == ShotStatus.SHOOTING) {
            var x = 140f
            var y = 220f
            arrowX = x
            arrowY = y

            // Déplacement : y diminue de 14dp, x varie selon l'angle (-30° -> -8dp, +30° -> +8dp)
            val stepY = -14f
            val stepX = bowAngle * (8f / 30f)

            var isMoving = true

            while (isMoving) {
                delay(40L)

                x += stepX
                y += stepY
                arrowX = x
                arrowY = y

                // Test de collision avec chaque cible visible
                for (i in targets.indices) {
                    val t = targets[i]
                    if (!t.isHit && x >= t.x && x <= (t.x + t.size) && y >= t.y && y <= (t.y + t.size)) {
                        targets[i] = t.copy(isHit = true)
                        score++
                        collectedEmojis.add(t.emoji)
                        hitMessage = "Hit! ${t.emoji} (Score: $score)"
                        shotStatus = ShotStatus.HIT
                        isMoving = false
                        break
                    }
                }

                // Test si la flèche sort du terrain (280 x 264 dp)
                if (isMoving && (y < -10f || x < -10f || x > 290f)) {
                    hitMessage = "Miss!"
                    shotStatus = ShotStatus.MISS
                    isMoving = false
                }
            }
        }
    }

    // APPLICATION PAR THEME
    HuntingChallengeTheme(darkTheme = isDarkMode) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            if (screenState == ScreenState.SETUP) {
                // --- ECRAN 1 : FORMULAIRE DE PROFIL ---
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "🏹 Hunting Challenge",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Text(
                                text = "Créer le profil du joueur",
                                fontSize = 16.sp
                            )

                            HorizontalDivider()

                            // Saisie du nom
                            OutlinedTextField(
                                value = playerName,
                                onValueChange = {
                                    playerName = it
                                    if (it.trim().isNotEmpty()) nameError = ""
                                },
                                label = { Text("Nom du joueur") },
                                isError = nameError.isNotEmpty(),
                                supportingText = {
                                    if (nameError.isNotEmpty()) {
                                        Text(text = nameError, color = MaterialTheme.colorScheme.error)
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Choix exclusif de difficulté (Checkbox)
                            Text(
                                text = "Niveau de difficulté :",
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Difficulty.entries.forEach { level ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Checkbox(
                                            checked = (difficulty == level),
                                            onCheckedChange = { if (it) difficulty = level }
                                        )
                                        Text(text = level.label, fontSize = 16.sp)
                                    }
                                }
                            }

                            HorizontalDivider()

                            // Mode sombre (Switch)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isDarkMode) "🌙 Mode Sombre" else "☀️ Mode Clair",
                                    fontSize = 16.sp
                                )
                                Switch(
                                    checked = isDarkMode,
                                    onCheckedChange = { isDarkMode = it }
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Bouton Start Game
                            Button(
                                onClick = {
                                    if (playerName.trim().isEmpty()) {
                                        nameError = "Veuillez saisir votre nom pour commencer !"
                                    } else {
                                        nameError = ""
                                        resetGame()
                                        screenState = ScreenState.GAME
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(text = "▶ Start Game", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                // --- ECRAN 2 : TERRAIN DE JEU ---
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Barre supérieure (Profil & Mode sombre)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Joueur : $playerName", fontWeight = FontWeight.Bold)
                                Text("Tir : $currentShot / 5  |  Level : ${difficulty.name}")
                            }
                            IconButton(onClick = { isDarkMode = !isDarkMode }) {
                                Text(if (isDarkMode) "🌙" else "☀️", fontSize = 20.sp)
                            }
                        }
                    }

                    // Chronomètre & Score
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (timeRemaining <= 3 && shotStatus == ShotStatus.AIMING)
                                MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "⏱️ ${timeRemaining}s",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "🎯 Score : $score / 5",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }

                    // Collection d'emojis
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🏆 Collection : ", fontWeight = FontWeight.Bold)
                            Text(
                                text = if (collectedEmojis.isEmpty()) "Aucune" else collectedEmojis.joinToString(" "),
                                fontSize = 18.sp
                            )
                        }
                    }

                    // TERRAIN (Box 280 x 264 dp)
                    Box(
                        modifier = Modifier
                            .size(280.dp, 264.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                            .background(if (isDarkMode) Color(0xFF1E2A38) else Color(0xFFE8F5E9))
                    ) {
                        // 1. Affichage des cibles non touchées
                        for (target in targets) {
                            if (!target.isHit) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = target.x.dp, y = target.y.dp)
                                        .size(target.size.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(target.emoji, fontSize = 24.sp)
                                }
                            }
                        }

                        // 2. Affichage de l'arc (Fixe à x = 140 dp, y = 220 dp)
                        Box(
                            modifier = Modifier
                                .offset(x = (140 - 16).dp, y = (220 - 16).dp)
                                .size(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🏹",
                                fontSize = 28.sp,
                                modifier = Modifier.rotate(bowAngle - 45f)
                            )
                        }

                        // 3. Affichage de la flèche lors du tir
                        if (shotStatus != ShotStatus.AIMING) {
                            Box(
                                modifier = Modifier
                                    .offset(x = (arrowX - 16).dp, y = (arrowY - 16).dp)
                                    .size(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "🏹",
                                    fontSize = 24.sp,
                                    modifier = Modifier.rotate(bowAngle - 45f)
                                )
                            }
                        }
                    }

                    // Commandes : Orienter l'arc (Left / Right)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Angle de l'Arc : ${bowAngle.toInt()}°", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Button(
                                    onClick = {
                                        if (bowAngle - 10f >= -50f) bowAngle -= 10f
                                    },
                                    enabled = (shotStatus == ShotStatus.AIMING && timeRemaining > 0)
                                ) {
                                    Text("◀ Left (-10°)")
                                }

                                Button(
                                    onClick = {
                                        if (bowAngle + 10f <= 50f) bowAngle += 10f
                                    },
                                    enabled = (shotStatus == ShotStatus.AIMING && timeRemaining > 0)
                                ) {
                                    Text("Right (+10°) ▶")
                                }
                            }
                        }
                    }

                    // Résultat du tir & Bouton Suivant
                    AnimatedVisibility(visible = (shotStatus == ShotStatus.HIT || shotStatus == ShotStatus.MISS)) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = if (shotStatus == ShotStatus.HIT) Color(0xFF4CAF50) else Color(0xFFE53935)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = hitMessage,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 18.sp
                                )

                                if (currentShot < 5) {
                                    Button(
                                        onClick = { nextShot() },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Color.Black
                                        )
                                    ) {
                                        Text("Next Shot", fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = { showResultsDialog = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Color.Black
                                        )
                                    ) {
                                        Text("See Results", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Dialogue de fin de partie (AlertDialog)
                    if (showResultsDialog) {
                        AlertDialog(
                            onDismissRequest = { },
                            title = { Text("🏆 Résultat de la partie", fontWeight = FontWeight.Bold) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Joueur : $playerName")
                                    Text("Niveau : ${difficulty.label}")
                                    Text("Score Final : $score / 5", fontWeight = FontWeight.Bold)
                                    Text(
                                        "Collection : " + if (collectedEmojis.isEmpty()) "Aucune" else collectedEmojis.joinToString(" "),
                                        fontSize = 20.sp
                                    )
                                }
                            },
                            confirmButton = {
                                Button(onClick = { resetGame() }) {
                                    Text("Play Again")
                                }
                            },
                            dismissButton = {
                                OutlinedButton(onClick = {
                                    playerName = ""
                                    screenState = ScreenState.SETUP
                                    showResultsDialog = false
                                }) {
                                    Text("New Profile")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
