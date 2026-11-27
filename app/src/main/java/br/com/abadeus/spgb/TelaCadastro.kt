
package br.com.abadeus.spgb

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalContext
import br.com.abadeus.spgb.data.AuthRepository
import kotlinx.coroutines.launch

private val CadastroVinho = Color(0xFF76252C)
private val CadastroVermelho = Color(0xFFB83B35)
private val CadastroCreme = Color(0xFFF4EBDD)
private val CadastroGrafite = Color(0xFF292522)

@Composable
fun TelaCadastro(
    onVoltar: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val authRepository = remember {
        AuthRepository(context.applicationContext)
    }

    var nome by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var login by remember { mutableStateOf("") }
    var senha by remember { mutableStateOf("") }
    var confirmarSenha by remember { mutableStateOf("") }

    var mostrarSenha by remember { mutableStateOf(false) }
    var mostrarConfirmacao by remember { mutableStateOf(false) }

    var carregando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf("") }
    var cadastroRealizado by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CadastroCreme)
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 8.dp
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {

                Surface(
                    modifier = Modifier.size(68.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = CadastroVinho
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "A",
                            color = CadastroCreme,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Text(
                    text = "PAELLA BENEFICENTE",
                    color = CadastroVinho,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                if (cadastroRealizado) {

                    Text(
                        text = "Cadastro realizado!",
                        color = CadastroVinho,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Sua conta de comprador foi criada com sucesso. Agora você já pode entrar no SGPB.",
                        color = CadastroGrafite,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 21.sp
                    )

                    Button(
                        onClick = onVoltar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CadastroVinho
                        )
                    ) {
                        Text(
                            "Ir para o login",
                            fontWeight = FontWeight.Bold
                        )
                    }

                } else {

                    Text(
                        text = "Criar minha conta",
                        color = CadastroGrafite,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Cadastre-se para participar da Paella Beneficente.",
                        color = CadastroGrafite.copy(alpha = 0.75f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )

                    OutlinedTextField(
                        value = nome,
                        onValueChange = {
                            nome = it
                            erro = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Nome completo") },
                        placeholder = { Text("Digite seu nome completo") },
                        singleLine = true,
                        enabled = !carregando,
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            erro = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("E-mail") },
                        placeholder = { Text("seuemail@exemplo.com") },
                        singleLine = true,
                        enabled = !carregando,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = login,
                        onValueChange = {
                            login = it
                            erro = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Nome de usuário") },
                        placeholder = { Text("Escolha seu usuário") },
                        singleLine = true,
                        enabled = !carregando,
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = senha,
                        onValueChange = {
                            senha = it
                            erro = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Senha") },
                        placeholder = { Text("Mínimo de 8 caracteres") },
                        singleLine = true,
                        enabled = !carregando,
                        visualTransformation = if (mostrarSenha) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            TextButton(
                                onClick = {
                                    mostrarSenha = !mostrarSenha
                                }
                            ) {
                                Text(
                                    if (mostrarSenha) "Ocultar" else "Mostrar",
                                    color = CadastroVinho,
                                    fontSize = 12.sp
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = confirmarSenha,
                        onValueChange = {
                            confirmarSenha = it
                            erro = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Confirmar senha") },
                        placeholder = { Text("Digite a senha novamente") },
                        singleLine = true,
                        enabled = !carregando,
                        visualTransformation = if (mostrarConfirmacao) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            TextButton(
                                onClick = {
                                    mostrarConfirmacao = !mostrarConfirmacao
                                }
                            ) {
                                Text(
                                    if (mostrarConfirmacao) "Ocultar" else "Mostrar",
                                    color = CadastroVinho,
                                    fontSize = 12.sp
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (erro.isNotBlank()) {
                        Text(
                            text = erro,
                            color = CadastroVermelho,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = {
                            erro = ""

                            when {
                                nome.trim().isBlank() -> {
                                    erro = "Informe seu nome completo."
                                }

                                email.trim().isBlank() -> {
                                    erro = "Informe seu e-mail."
                                }

                                !android.util.Patterns.EMAIL_ADDRESS
                                    .matcher(email.trim()).matches() -> {
                                    erro = "Informe um e-mail válido."
                                }

                                login.trim().isBlank() -> {
                                    erro = "Escolha um nome de usuário."
                                }

                                senha.length < 8 -> {
                                    erro = "A senha precisa ter pelo menos 8 caracteres."
                                }

                                confirmarSenha.isBlank() -> {
                                    erro = "Confirme sua senha."
                                }

                                senha != confirmarSenha -> {
                                    erro = "As senhas não são iguais."
                                }

                                else -> {
                                    carregando = true

                                    scope.launch {
                                        try {
                                            authRepository.cadastrar(
                                                nome = nome.trim(),
                                                email = email.trim(),
                                                login = login.trim(),
                                                senha = senha
                                            )

                                            cadastroRealizado = true

                                        } catch (e: Exception) {
                                            erro = "Não foi possível realizar o cadastro. Verifique os dados ou tente outro e-mail ou usuário."
                                        } finally {
                                            carregando = false
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        enabled = !carregando,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CadastroVinho,
                            disabledContainerColor = CadastroVinho.copy(
                                alpha = 0.55f
                            )
                        )
                    ) {
                        if (carregando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                "Criar minha conta",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }

                    Text(
                        text = "O cadastro cria automaticamente uma conta de comprador.",
                        color = CadastroGrafite.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )

                    TextButton(
                        onClick = onVoltar,
                        enabled = !carregando
                    ) {
                        Text(
                            "Já tenho uma conta. Voltar ao login",
                            color = CadastroVinho
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "ABADEUS • Solidariedade que transforma vidas.",
            color = CadastroGrafite,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}
