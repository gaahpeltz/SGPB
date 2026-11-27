
package br.com.abadeus.spgb

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.com.abadeus.spgb.data.PerfilUsuarioApi
import br.com.abadeus.spgb.data.UsuarioAdminApi
import br.com.abadeus.spgb.data.UsuarioRepository
import kotlinx.coroutines.launch

@Composable
fun TelaGerenciarUsuarios(
    onVoltar: () -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember {
        UsuarioRepository(context.applicationContext)
    }
    val scope = rememberCoroutineScope()

    var usuarios by remember {
        mutableStateOf<List<UsuarioAdminApi>>(emptyList())
    }

    var perfis by remember {
        mutableStateOf<List<PerfilUsuarioApi>>(emptyList())
    }

    var nome by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var login by remember { mutableStateOf("") }
    var senha by remember { mutableStateOf("") }

    var perfilSelecionado by remember {
        mutableStateOf<PerfilUsuarioApi?>(null)
    }

    var menuAberto by remember { mutableStateOf(false) }

    var carregando by remember { mutableStateOf(true) }
    var cadastrando by remember { mutableStateOf(false) }
    var mensagem by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf(false) }

    var usuarioEditando by remember {
        mutableStateOf<UsuarioAdminApi?>(null)
    }

    var nomeEdicao by remember { mutableStateOf("") }
    var emailEdicao by remember { mutableStateOf("") }
    var loginEdicao by remember { mutableStateOf("") }
    var perfilEdicao by remember {
        mutableStateOf<PerfilUsuarioApi?>(null)
    }
    var menuEdicaoAberto by remember { mutableStateOf(false) }
    var salvandoEdicao by remember { mutableStateOf(false) }

    suspend fun carregarDados() {
        carregando = true

        try {
            perfis = repository.listarPerfis().filter {
                it.nome.uppercase() in listOf(
                    "ORGANIZADOR",
                    "ATENDENTE",
                    "RESPONSAVEL_RETIRADA"
                )
            }

            usuarios = repository.listarUsuarios()

            if (perfilSelecionado == null) {
                perfilSelecionado = perfis.firstOrNull()
            }
        } catch (e: Exception) {
            erro = true
            mensagem = e.message ?: "Erro ao carregar dados."
        } finally {
            carregando = false
        }
    }

    LaunchedEffect(Unit) {
        carregarDados()
    }

    Scaffold { paddingValues ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Gerenciar usuários",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Button(onClick = onVoltar) {
                        Text("Voltar")
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Cadastrar novo usuário",
                            style = MaterialTheme.typography.titleMedium
                        )

                        OutlinedTextField(
                            value = nome,
                            onValueChange = { nome = it },
                            label = { Text("Nome completo") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("E-mail") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = login,
                            onValueChange = { login = it },
                            label = { Text("Login") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = senha,
                            onValueChange = { senha = it },
                            label = { Text("Senha") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Text("Selecione o perfil:")

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { menuAberto = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    perfilSelecionado?.nome
                                        ?: "Selecione um perfil"
                                )
                            }

                            DropdownMenu(
                                expanded = menuAberto,
                                onDismissRequest = {
                                    menuAberto = false
                                }
                            ) {
                                perfis.forEach { perfil ->
                                    DropdownMenuItem(
                                        text = { Text(perfil.nome) },
                                        onClick = {
                                            perfilSelecionado = perfil
                                            menuAberto = false
                                        }
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    try {
                                        cadastrando = true
                                        erro = false
                                        mensagem = ""

                                        val perfil = perfilSelecionado
                                            ?: throw Exception(
                                                "Selecione um perfil."
                                            )

                                        repository.cadastrarUsuario(
                                            nome = nome,
                                            email = email,
                                            login = login,
                                            senha = senha,
                                            perfil = perfil.nome
                                        )

                                        nome = ""
                                        email = ""
                                        login = ""
                                        senha = ""

                                        mensagem =
                                            "Usuário cadastrado com sucesso!"

                                        carregarDados()
                                    } catch (e: Exception) {
                                        erro = true
                                        mensagem = e.message
                                            ?: "Erro ao cadastrar usuário."
                                    } finally {
                                        cadastrando = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !cadastrando
                        ) {
                            if (cadastrando) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text("Cadastrar usuário")
                            }
                        }

                        if (mensagem.isNotBlank()) {
                            Text(
                                mensagem,
                                color = if (erro) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Usuários cadastrados: ${usuarios.size}",
                        style = MaterialTheme.typography.titleMedium
                    )

                    TextButton(
                        onClick = {
                            scope.launch { carregarDados() }
                        }
                    ) {
                        Text("Atualizar")
                    }
                }
            }

            if (carregando) {
                item {
                    CircularProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else if (usuarios.isEmpty()) {
                item {
                    Text("Nenhum usuário encontrado.")
                }
            } else {
                items(
                    items = usuarios,
                    key = { it.id }
                ) { usuario ->

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                usuario.nome,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text("E-mail: ${usuario.email}")
                            Text("Login: ${usuario.login}")
                            Text("Perfil: ${usuario.perfil}")

                            Text(
                                if (usuario.ativo) {
                                    "Status: Ativo"
                                } else {
                                    "Status: Inativo"
                                },
                                color = if (usuario.ativo) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        nomeEdicao = usuario.nome
                                        emailEdicao = usuario.email
                                        loginEdicao = usuario.login ?: ""
                                        perfilEdicao = perfis.firstOrNull {
                                            it.nome.equals(
                                                usuario.perfil,
                                                ignoreCase = true
                                            )
                                        }
                                        usuarioEditando = usuario
                                        mensagem = ""
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Editar")
                                }

                                Button(
                                    onClick = {
                                        scope.launch {
                                            try {
                                                erro = false
                                                mensagem = ""

                                                repository.alterarStatus(
                                                    id = usuario.id,
                                                    ativo = !usuario.ativo
                                                )

                                                mensagem =
                                                    if (usuario.ativo) {
                                                        "Usuário desativado."
                                                    } else {
                                                        "Usuário reativado."
                                                    }

                                                carregarDados()
                                            } catch (e: Exception) {
                                                erro = true
                                                mensagem = e.message
                                                    ?: "Erro ao alterar status."
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (usuario.ativo) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                ) {
                                    Text(
                                        if (usuario.ativo) {
                                            "Desativar"
                                        } else {
                                            "Reativar"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    usuarioEditando?.let { usuario ->

        AlertDialog(
            onDismissRequest = {
                if (!salvandoEdicao) {
                    usuarioEditando = null
                }
            },
            title = {
                Text("Editar usuário")
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nomeEdicao,
                        onValueChange = { nomeEdicao = it },
                        label = { Text("Nome") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = emailEdicao,
                        onValueChange = { emailEdicao = it },
                        label = { Text("E-mail") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = loginEdicao,
                        onValueChange = { loginEdicao = it },
                        label = { Text("Login") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                menuEdicaoAberto = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                perfilEdicao?.nome
                                    ?: "Selecione o perfil"
                            )
                        }

                        DropdownMenu(
                            expanded = menuEdicaoAberto,
                            onDismissRequest = {
                                menuEdicaoAberto = false
                            }
                        ) {
                            perfis.forEach { perfil ->
                                DropdownMenuItem(
                                    text = { Text(perfil.nome) },
                                    onClick = {
                                        perfilEdicao = perfil
                                        menuEdicaoAberto = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !salvandoEdicao,
                    onClick = {
                        scope.launch {
                            try {
                                salvandoEdicao = true
                                erro = false

                                val perfil = perfilEdicao
                                    ?: throw Exception(
                                        "Selecione um perfil."
                                    )

                                repository.editarUsuario(
                                    id = usuario.id,
                                    nome = nomeEdicao,
                                    email = emailEdicao,
                                    login = loginEdicao,
                                    perfil = perfil.nome
                                )

                                usuarioEditando = null
                                mensagem = "Usuário atualizado com sucesso!"

                                carregarDados()
                            } catch (e: Exception) {
                                erro = true
                                mensagem = e.message
                                    ?: "Erro ao editar usuário."
                            } finally {
                                salvandoEdicao = false
                            }
                        }
                    }
                ) {
                    Text(
                        if (salvandoEdicao) "Salvando..." else "Salvar"
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        usuarioEditando = null
                    },
                    enabled = !salvandoEdicao
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
