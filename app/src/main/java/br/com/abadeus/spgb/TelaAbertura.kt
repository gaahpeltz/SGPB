
package br.com.abadeus.spgb

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val VinhoEscuro = Color(0xFF351016)
private val Vinho = Color(0xFF76252C)
private val Dourado = Color(0xFFD7AE68)
private val Creme = Color(0xFFF4EBDD)

@Composable
fun TelaAbertura(onFinished: () -> Unit) {

    var letrasVisiveis by remember { mutableIntStateOf(0) }
    var mostrarTexto by remember { mutableStateOf(false) }
    var mostrarRodape by remember { mutableStateOf(false) }

    val animacao = rememberInfiniteTransition(label = "animacao")

    val movimento by animacao.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "movimento"
    )

    val fumaca by animacao.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fumaca"
    )

    val progresso by animacao.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "progresso"
    )

    LaunchedEffect(Unit) {
        delay(300)

        for (i in 1..4) {
            letrasVisiveis = i
            delay(180)
        }

        delay(250)
        mostrarTexto = true

        delay(350)
        mostrarRodape = true

        delay(2800)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        VinhoEscuro,
                        Vinho,
                        Color(0xFF45151D)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {

        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val centroX = size.width / 2
            val centroY = size.height / 2

            drawCircle(
                color = Dourado.copy(alpha = 0.045f),
                radius = size.width * 0.48f,
                center = androidx.compose.ui.geometry.Offset(centroX, centroY)
            )

            drawCircle(
                color = Dourado.copy(alpha = 0.035f),
                radius = size.width * 0.38f,
                center = androidx.compose.ui.geometry.Offset(centroX, centroY),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {

            // PAELLA ILUSTRADA

            Canvas(
                modifier = Modifier
                    .width(290.dp)
                    .height(225.dp)
            ) {

                val largura = size.width
                val altura = size.height

                val centroX = largura / 2
                val centroY = altura * 0.60f

                // Fumaca animada

                for (i in 0..2) {
                    val deslocamento = (fumaca * 35f + i * 23f) % 65f
                    val alpha = (1f - deslocamento / 75f) * 0.30f

                    val caminho = Path().apply {
                        moveTo(
                            centroX - 38f + i * 35f,
                            centroY - 80f - deslocamento
                        )

                        cubicTo(
                            centroX - 55f + i * 35f,
                            centroY - 105f - deslocamento,
                            centroX - 10f + i * 35f,
                            centroY - 120f - deslocamento,
                            centroX - 25f + i * 35f,
                            centroY - 145f - deslocamento
                        )
                    }

                    drawPath(
                        path = caminho,
                        color = Creme.copy(alpha = alpha),
                        style = Stroke(
                            width = 5f,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    )
                }

                // Alcas da panela

                drawOval(
                    color = Color(0xFF29201C),
                    topLeft = androidx.compose.ui.geometry.Offset(
                        centroX - 133f,
                        centroY - 10f
                    ),
                    size = androidx.compose.ui.geometry.Size(42f, 25f)
                )

                drawOval(
                    color = Color(0xFF29201C),
                    topLeft = androidx.compose.ui.geometry.Offset(
                        centroX + 91f,
                        centroY - 10f
                    ),
                    size = androidx.compose.ui.geometry.Size(42f, 25f)
                )

                // Corpo da panela

                drawOval(
                    color = Color(0xFF241B19),
                    topLeft = androidx.compose.ui.geometry.Offset(
                        centroX - 116f,
                        centroY - 37f
                    ),
                    size = androidx.compose.ui.geometry.Size(232f, 112f)
                )

                // Borda dourada

                drawOval(
                    color = Dourado,
                    topLeft = androidx.compose.ui.geometry.Offset(
                        centroX - 112f,
                        centroY - 43f
                    ),
                    size = androidx.compose.ui.geometry.Size(224f, 103f),
                    style = Stroke(width = 8f)
                )

                // Arroz

                drawOval(
                    color = Color(0xFFE8B94F),
                    topLeft = androidx.compose.ui.geometry.Offset(
                        centroX - 100f,
                        centroY - 34f
                    ),
                    size = androidx.compose.ui.geometry.Size(200f, 82f)
                )

                // Graos de arroz

                for (i in 0..65) {
                    val x = centroX - 88f + ((i * 37) % 177)
                    val y = centroY - 24f + ((i * 19) % 61)

                    drawLine(
                        color = Color(0xFFFFE19A),
                        start = androidx.compose.ui.geometry.Offset(x, y),
                        end = androidx.compose.ui.geometry.Offset(x + 5f, y + 2f),
                        strokeWidth = 2.8f,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                }

                // Ervilhas

                val ervilhas = listOf(
                    -65f to -10f,
                    -30f to 13f,
                    12f to -20f,
                    58f to 8f,
                    78f to -13f,
                    -5f to 25f,
                    -78f to 20f
                )

                ervilhas.forEach { (x, y) ->
                    drawCircle(
                        color = Color(0xFF527B3B),
                        radius = 5f,
                        center = androidx.compose.ui.geometry.Offset(
                            centroX + x,
                            centroY + y
                        )
                    )

                    drawCircle(
                        color = Color(0xFF91B65A),
                        radius = 1.8f,
                        center = androidx.compose.ui.geometry.Offset(
                            centroX + x - 1f,
                            centroY + y - 2f
                        )
                    )
                }

                // Mexilhoes

                val mexilhoes = listOf(
                    -65f to -22f,
                    0f to -25f,
                    65f to -20f
                )

                mexilhoes.forEach { (x, y) ->

                    val shell = Path().apply {
                        moveTo(centroX + x - 17f, centroY + y + 8f)
                        quadraticTo(
                            centroX + x - 15f,
                            centroY + y - 23f,
                            centroX + x,
                            centroY + y - 26f
                        )
                        quadraticTo(
                            centroX + x + 18f,
                            centroY + y - 20f,
                            centroX + x + 17f,
                            centroY + y + 8f
                        )
                        close()
                    }

                    drawPath(
                        shell,
                        Color(0xFF292F2A)
                    )

                    drawPath(
                        shell,
                        Color(0xFF71816A),
                        style = Stroke(width = 2.5f)
                    )

                    drawLine(
                        color = Color(0xFFB5BCA0),
                        start = androidx.compose.ui.geometry.Offset(
                            centroX + x,
                            centroY + y - 21f
                        ),
                        end = androidx.compose.ui.geometry.Offset(
                            centroX + x,
                            centroY + y + 5f
                        ),
                        strokeWidth = 2f
                    )
                }

                // Camarões

                val camaroes = listOf(
                    -35f to 15f,
                    35f to 20f
                )

                camaroes.forEach { (x, y) ->

                    val camarao = Path().apply {
                        moveTo(centroX + x - 18f, centroY + y)
                        cubicTo(
                            centroX + x - 20f,
                            centroY + y - 22f,
                            centroX + x + 17f,
                            centroY + y - 25f,
                            centroX + x + 19f,
                            centroY + y - 3f
                        )
                    }

                    drawPath(
                        camarao,
                        Color(0xFFE8754D),
                        style = Stroke(
                            width = 11f,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    )

                    drawPath(
                        camarao,
                        Color(0xFFFFB078),
                        style = Stroke(
                            width = 2f,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    )

                    for (j in 1..3) {
                        drawLine(
                            color = Color(0xFFB94E38),
                            start = androidx.compose.ui.geometry.Offset(
                                centroX + x - 10f + j * 7f,
                                centroY + y - 13f
                            ),
                            end = androidx.compose.ui.geometry.Offset(
                                centroX + x - 8f + j * 7f,
                                centroY + y - 5f
                            ),
                            strokeWidth = 2f
                        )
                    }
                }

                // Aneis de lula

                for (i in 0..2) {
                    drawOval(
                        color = Color(0xFFFFE6C4),
                        topLeft = androidx.compose.ui.geometry.Offset(
                            centroX - 76f + i * 14f,
                            centroY + 24f
                        ),
                        size = androidx.compose.ui.geometry.Size(12f, 8f),
                        style = Stroke(width = 3f)
                    )
                }

                // Pimentao vermelho

                val pimentao = Path().apply {
                    moveTo(centroX - 80f, centroY - 12f)
                    quadraticTo(
                        centroX - 60f,
                        centroY - 34f,
                        centroX - 45f,
                        centroY - 12f
                    )
                }

                drawPath(
                    pimentao,
                    Color(0xFFC94C3D),
                    style = Stroke(
                        width = 7f,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                )

                val pimentao2 = Path().apply {
                    moveTo(centroX + 30f, centroY + 15f)
                    quadraticTo(
                        centroX + 50f,
                        centroY - 4f,
                        centroX + 73f,
                        centroY + 12f
                    )
                }

                drawPath(
                    pimentao2,
                    Color(0xFFC94C3D),
                    style = Stroke(
                        width = 7f,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                )

                // Limao

                drawArc(
                    color = Color(0xFF8EAC48),
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(
                        centroX - 104f,
                        centroY - 70f
                    ),
                    size = androidx.compose.ui.geometry.Size(45f, 45f),
                    style = Stroke(width = 8f)
                )

                drawArc(
                    color = Color(0xFFFFE58B),
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(
                        centroX - 100f,
                        centroY - 66f
                    ),
                    size = androidx.compose.ui.geometry.Size(37f, 37f),
                    style = Stroke(width = 3f)
                )

                // Brilho na panela

                drawArc(
                    color = Creme.copy(alpha = 0.35f),
                    startAngle = 205f,
                    sweepAngle = 65f,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(
                        centroX - 105f,
                        centroY - 33f
                    ),
                    size = androidx.compose.ui.geometry.Size(210f, 80f),
                    style = Stroke(width = 2f)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // LOGOTIPO SGPB

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {

                val letras = listOf("S", "G", "P", "B")

                letras.forEachIndexed { index, letra ->

                    Text(
                        text = if (letrasVisiveis > index) letra else " ",
                        color = Dourado,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.offset(y = movimento.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            if (mostrarTexto) {

                Text(
                    text = "PAELLA BENEFICENTE",
                    color = Creme,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (mostrarRodape) {

                Text(
                    text = "ABADEUS",
                    color = Dourado,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 5.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Solidariedade que transforma vidas",
                    color = Creme.copy(alpha = 0.8f),
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(35.dp))

            // BARRA DE CARREGAMENTO

            Box(
                modifier = Modifier
                    .width(145.dp)
                    .height(3.dp)
                    .background(
                        Creme.copy(alpha = 0.2f)
                    )
            ) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth(progresso)
                        .fillMaxHeight()
                        .background(Dourado)
                )
            }
        }
    }
}
