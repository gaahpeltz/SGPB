package br.com.abadeus.spgb

import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.abadeus.spgb.data.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaEventos(
    repository: CatalogoRepository,
    onVoltar: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var eventos by remember { mutableStateOf<List<EventoApi>>(emptyList()) }
    var carregando by remember { mutableStateOf(false) }
    var mensagem by remember { mutableStateOf("") }
    var eventoEditando by remember { mutableStateOf<EventoApi?>(null) }

    var nome by remember { mutableStateOf("") }
    var descricao by remember { mutableStateOf("") }
    var dataEvento by remember { mutableStateOf("") }
    var local by remember { mutableStateOf("") }
    var endereco by remember { mutableStateOf("") }
    var imagemUrl by remember { mutableStateOf("") }
    val seletorFotoEvento = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            imagemUrl = codificarImagem(context, uri) ?: ""
            if (imagemUrl.isBlank()) mensagem = "Não foi possível carregar essa imagem."
        }
    }
    var mostrarCalendario by remember { mutableStateOf(false) }
    var mostrarCalendarioInicio by remember { mutableStateOf(false) }
    var mostrarCalendarioFim by remember { mutableStateOf(false) }

    var eventoLotes by remember { mutableStateOf<EventoApi?>(null) }
    var lotesEvento by remember { mutableStateOf<List<LoteApi>>(emptyList()) }
    var loteSelecionado by remember { mutableStateOf<LoteApi?>(null) }
    var produtosLote by remember { mutableStateOf<List<ProdutoLoteApi>>(emptyList()) }
    var nomeLote by remember { mutableStateOf("") }
    var inicioLote by remember { mutableStateOf("") }
    var fimLote by remember { mutableStateOf("") }
    var nomeProduto by remember { mutableStateOf("") }
    var descricaoProduto by remember { mutableStateOf("") }
    var precoProduto by remember { mutableStateOf("") }
    var quantidadeProduto by remember { mutableStateOf("") }

    fun limparFormulario() {
        eventoEditando = null
        nome = ""
        descricao = ""
        dataEvento = ""
        local = ""
        endereco = ""
        imagemUrl = ""
    }

    fun carregarEventos() {
        scope.launch {
            carregando = true
            try {
                eventos = repository.listarEventos()
                mensagem = ""
            } catch (e: Exception) {
                mensagem = e.message ?: "Erro ao carregar eventos."
            } finally {
                carregando = false
            }
        }
    }

    fun carregarLotes(evento: EventoApi) {
        scope.launch {
            carregando = true
            try {
                eventoLotes = evento
                loteSelecionado = null
                produtosLote = emptyList()
                lotesEvento = repository.listarLotes(evento.id)
                mensagem = if (lotesEvento.isEmpty()) "Nenhum lote cadastrado para este evento." else ""
            } catch (e: Exception) {
                mensagem = e.message ?: "Erro ao carregar lotes."
            } finally {
                carregando = false
            }
        }
    }

    fun selecionarLote(lote: LoteApi) {
        scope.launch {
            carregando = true
            try {
                loteSelecionado = lote
                produtosLote = repository.listarProdutosDoLote(lote.id)
                mensagem = ""
            } catch (e: Exception) {
                mensagem = e.message ?: "Erro ao carregar produtos do lote."
            } finally {
                carregando = false
            }
        }
    }

    fun salvarEvento() {
        if (nome.isBlank() || dataEvento.isBlank() || local.isBlank()) {
            mensagem = "Preencha nome, data e local."
            return
        }
        scope.launch {
            carregando = true
            try {
                val dados = EventoCadastroRequest(
                    nome = nome.trim(),
                    descricao = descricao.trim(),
                    dataEvento = dataEvento.trim(),
                    local = local.trim(),
                    endereco = endereco.trim(),
                    imagemUrl = imagemUrl.trim().ifBlank { null }
                )
                val atual = eventoEditando
                if (atual == null) {
                    repository.cadastrarEvento(dados)
                    mensagem = "Evento cadastrado com sucesso!"
                } else {
                    repository.editarEvento(atual.id, dados)
                    mensagem = "Evento atualizado com sucesso!"
                }
                limparFormulario()
                eventos = repository.listarEventos()
            } catch (e: Exception) {
                mensagem = e.message ?: "Erro ao salvar evento."
            } finally {
                carregando = false
            }
        }
    }

    fun alterarStatus(evento: EventoApi, novoStatus: String) {
        scope.launch {
            carregando = true
            try {
                repository.atualizarStatusEvento(evento.id, novoStatus)
                eventos = repository.listarEventos()
                mensagem = "Status atualizado com sucesso!"
            } catch (e: Exception) {
                mensagem = e.message ?: "Erro ao alterar status."
            } finally {
                carregando = false
            }
        }
    }

    fun salvarLote() {
        val evento = eventoLotes ?: return
        if (nomeLote.isBlank() || inicioLote.isBlank() || fimLote.isBlank()) {
            mensagem = "Preencha nome, data inicial e data final do lote."
            return
        }
        if (!runCatching { LocalDate.parse(inicioLote) }.isSuccess ||
            !runCatching { LocalDate.parse(fimLote) }.isSuccess) {
            mensagem = "Use as datas no formato AAAA-MM-DD."
            return
        }
        if (fimLote <= inicioLote) {
            mensagem = "A data final deve ser posterior à data inicial."
            return
        }
        scope.launch {
            carregando = true
            try {
                repository.cadastrarLote(
                    LoteCadastroRequest(
                        eventoId = evento.id,
                        nome = nomeLote.trim(),
                        dataInicio = inicioLote.trim(),
                        dataFim = fimLote.trim()
                    )
                )
                nomeLote = ""
                inicioLote = ""
                fimLote = ""
                lotesEvento = repository.listarLotes(evento.id)
                mensagem = "Lote cadastrado com sucesso! Agora selecione-o para adicionar produtos."
            } catch (e: Exception) {
                mensagem = e.message ?: "Erro ao cadastrar lote."
            } finally {
                carregando = false
            }
        }
    }

    fun adicionarProdutoAoLote() {
        val evento = eventoLotes ?: return
        val lote = loteSelecionado ?: return
        val preco = precoProduto.replace(",", ".").toDoubleOrNull()
        val quantidade = quantidadeProduto.toIntOrNull()
        if (nomeProduto.isBlank() || preco == null || preco < 0 || quantidade == null || quantidade < 0) {
            mensagem = "Informe nome, preço válido e quantidade inteira."
            return
        }
        scope.launch {
            carregando = true
            try {
                val produto = repository.cadastrarProduto(
                    ProdutoCadastroRequest(
                        eventoId = evento.id,
                        nome = nomeProduto.trim(),
                        descricao = descricaoProduto.trim().ifBlank { null },
                        preco = preco,
                        imagemUrl = null
                    )
                )
                repository.associarProdutoAoLote(
                    LoteProdutoCadastroRequest(
                        loteId = lote.id,
                        produtoId = produto.id,
                        preco = preco,
                        quantidadeTotal = quantidade
                    )
                )
                nomeProduto = ""
                descricaoProduto = ""
                precoProduto = ""
                quantidadeProduto = ""
                produtosLote = repository.listarProdutosDoLote(lote.id)
                mensagem = "Produto cadastrado e associado ao lote com sucesso!"
            } catch (e: Exception) {
                mensagem = e.message ?: "Erro ao adicionar produto ao lote."
            } finally {
                carregando = false
            }
        }
    }

    LaunchedEffect(Unit) {
        carregarEventos()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Gestão de eventos", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onVoltar) { Text("Voltar") }
            }
        }

        item {
            Text(
                if (eventoEditando == null) "Cadastrar novo evento" else "Editar evento",
                style = MaterialTheme.typography.titleLarge
            )
        }
        item {
            OutlinedTextField(
                value = nome, onValueChange = { nome = it },
                label = { Text("Nome do evento") },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )
        }
        item {
            OutlinedTextField(
                value = descricao, onValueChange = { descricao = it },
                label = { Text("Descrição") },
                modifier = Modifier.fillMaxWidth(), minLines = 2
            )
        }
        item {
            OutlinedTextField(
                value = dataEvento, onValueChange = {},
                readOnly = true, label = { Text("Data do evento") },
                placeholder = { Text("Selecione a data no calendário") },
                modifier = Modifier.fillMaxWidth().clickable { mostrarCalendario = true },
                trailingIcon = {
                    TextButton(onClick = { mostrarCalendario = true }) { Text("Calendário") }
                }
            )
        }
        item {
            OutlinedTextField(
                value = local, onValueChange = { local = it },
                label = { Text("Local") }, modifier = Modifier.fillMaxWidth(), singleLine = true
            )
        }
        item {
            OutlinedTextField(
                value = endereco, onValueChange = { endereco = it },
                label = { Text("Endereço") }, modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Foto do evento", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { seletorFotoEvento.launch("image/*") }) {
                    Text(if (imagemUrl.startsWith("data:image/")) "Trocar foto do evento" else "Selecionar foto da galeria")
                }
                val previaEvento = remember(imagemUrl) { decodificarImagem(imagemUrl) }
                if (previaEvento != null) {
                    Image(
                        bitmap = previaEvento,
                        contentDescription = "Foto selecionada para o evento",
                        modifier = Modifier.fillMaxWidth().height(170.dp),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text("A foto será enviada e ficará disponível para os usuários do aplicativo.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { salvarEvento() }, enabled = !carregando) {
                    Text(if (eventoEditando == null) "Cadastrar" else "Salvar alterações")
                }
                if (eventoEditando != null) {
                    OutlinedButton(onClick = { limparFormulario() }) { Text("Cancelar edição") }
                }
            }
        }

        if (mensagem.isNotBlank()) {
            item { Text(mensagem, color = MaterialTheme.colorScheme.primary) }
        }

        item {
            HorizontalDivider()
            Text("Eventos cadastrados (${eventos.size})", style = MaterialTheme.typography.titleLarge)
        }

        if (carregando) {
            item { Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                CircularProgressIndicator()
            } }
        }

        if (eventos.isEmpty() && !carregando) {
            item { Text("Nenhum evento cadastrado.") }
        }

        items(eventos, key = { it.id }) { evento ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val imagemEvento = remember(evento.imagemUrl) { decodificarImagem(evento.imagemUrl) }
                    if (imagemEvento != null) {
                        Image(
                            bitmap = imagemEvento,
                            contentDescription = "Foto do evento ${evento.nome}",
                            modifier = Modifier.fillMaxWidth().height(150.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Text(evento.nome, style = MaterialTheme.typography.titleLarge)
                    Text("Data: ${evento.dataEvento ?: ""}")
                    Text("Local: ${evento.local ?: ""}")
                    Text("Status: ${evento.status}")
                    if (!evento.descricao.isNullOrBlank()) Text("Descrição: ${evento.descricao}")
                    if (!evento.endereco.isNullOrBlank()) Text("Endereço: ${evento.endereco}")

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            eventoEditando = evento
                            nome = evento.nome
                            descricao = evento.descricao ?: ""
                            dataEvento = evento.dataEvento?.take(10) ?: ""
                            local = evento.local ?: ""
                            endereco = evento.endereco ?: ""
                            imagemUrl = evento.imagemUrl ?: ""
                        }) { Text("Editar") }

                        if (evento.status == "RASCUNHO") {
                            Button(onClick = { alterarStatus(evento, "ABERTO") }) { Text("Abrir") }
                        }
                        if (evento.status == "ABERTO") {
                            OutlinedButton(onClick = { alterarStatus(evento, "ENCERRADO") }) { Text("Encerrar") }
                        }
                    }
                    if (evento.status != "CANCELADO") {
                        TextButton(onClick = { alterarStatus(evento, "CANCELADO") }) {
                            Text("Cancelar evento")
                        }
                    }
                    Button(
                        onClick = {
                            if (eventoLotes?.id == evento.id) {
                                eventoLotes = null
                                loteSelecionado = null
                            } else carregarLotes(evento)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (eventoLotes?.id == evento.id) "Fechar gestão de lotes" else "Gerenciar lotes e produtos")
                    }

                    if (eventoLotes?.id == evento.id) {
                        HorizontalDivider()
                        Text("Cadastrar lote", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = nomeLote, onValueChange = { nomeLote = it },
                            label = { Text("Nome do lote (ex.: 1º lote)") },
                            modifier = Modifier.fillMaxWidth(), singleLine = true
                        )
                        OutlinedTextField(
                            value = inicioLote, onValueChange = {}, readOnly = true,
                            label = { Text("Início das vendas") },
                            placeholder = { Text("Selecione a data") },
                            modifier = Modifier.fillMaxWidth().clickable { mostrarCalendarioInicio = true },
                            trailingIcon = { TextButton(onClick = { mostrarCalendarioInicio = true }) { Text("Calendário") } }
                        )
                        OutlinedTextField(
                            value = fimLote, onValueChange = {}, readOnly = true,
                            label = { Text("Fim das vendas") },
                            placeholder = { Text("Selecione a data") },
                            modifier = Modifier.fillMaxWidth().clickable { mostrarCalendarioFim = true },
                            trailingIcon = { TextButton(onClick = { mostrarCalendarioFim = true }) { Text("Calendário") } }
                        )
                        Button(onClick = { salvarLote() }, enabled = !carregando) {
                            Text("Cadastrar lote")
                        }

                        Text("Lotes cadastrados (${lotesEvento.size})", style = MaterialTheme.typography.titleMedium)
                        if (lotesEvento.isEmpty()) Text("Nenhum lote cadastrado.")
                        lotesEvento.forEach { lote ->
                            OutlinedButton(
                                onClick = { selecionarLote(lote) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${lote.nome} • ${lote.dataInicio?.take(10) ?: ""} até ${lote.dataFim?.take(10) ?: ""}")
                            }
                        }

                        loteSelecionado?.let { lote ->
                            HorizontalDivider()
                            Text("Produtos do lote: ${lote.nome}", style = MaterialTheme.typography.titleMedium)
                            if (produtosLote.isEmpty()) Text("Nenhum produto associado a este lote.")
                            produtosLote.forEach { p ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(p.produto, style = MaterialTheme.typography.titleSmall)
                                        Text("R$ ${"%.2f".format(p.preco)} • disponível: ${p.quantidadeDisponivel}")
                                    }
                                }
                            }

                            Text("Adicionar produto ao lote", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = nomeProduto, onValueChange = { nomeProduto = it },
                                label = { Text("Nome do produto/kit") },
                                modifier = Modifier.fillMaxWidth(), singleLine = true
                            )
                            OutlinedTextField(
                                value = descricaoProduto, onValueChange = { descricaoProduto = it },
                                label = { Text("Descrição (opcional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = precoProduto, onValueChange = { precoProduto = it },
                                label = { Text("Preço (ex.: 50,00)") },
                                modifier = Modifier.fillMaxWidth(), singleLine = true
                            )
                            OutlinedTextField(
                                value = quantidadeProduto, onValueChange = { quantidadeProduto = it },
                                label = { Text("Quantidade em estoque") },
                                modifier = Modifier.fillMaxWidth(), singleLine = true
                            )
                            Button(
                                onClick = { adicionarProdutoAoLote() },
                                enabled = !carregando,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Cadastrar e adicionar ao lote") }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    if (mostrarCalendario) {
        val dataInicialMillis = remember(dataEvento) {
            runCatching {
                LocalDate.parse(dataEvento.take(10))
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli()
            }.getOrNull()
        }
        val estadoCalendario = rememberDatePickerState(initialSelectedDateMillis = dataInicialMillis)
        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    estadoCalendario.selectedDateMillis?.let { millis ->
                        dataEvento = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    mostrarCalendario = false
                }) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendario = false }) { Text("Cancelar") }
            }
        ) { DatePicker(state = estadoCalendario) }
    }

    if (mostrarCalendarioInicio) {
        val millis = remember(inicioLote) { runCatching { LocalDate.parse(inicioLote).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull() }
        val state = rememberDatePickerState(initialSelectedDateMillis = millis)
        DatePickerDialog(
            onDismissRequest = { mostrarCalendarioInicio = false },
            confirmButton = { TextButton(onClick = {
                state.selectedDateMillis?.let { inicioLote = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString() }
                mostrarCalendarioInicio = false
            }) { Text("Confirmar") } },
            dismissButton = { TextButton(onClick = { mostrarCalendarioInicio = false }) { Text("Cancelar") } }
        ) { DatePicker(state = state) }
    }

    if (mostrarCalendarioFim) {
        val millis = remember(fimLote) { runCatching { LocalDate.parse(fimLote).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull() }
        val state = rememberDatePickerState(initialSelectedDateMillis = millis)
        DatePickerDialog(
            onDismissRequest = { mostrarCalendarioFim = false },
            confirmButton = { TextButton(onClick = {
                state.selectedDateMillis?.let { fimLote = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString() }
                mostrarCalendarioFim = false
            }) { Text("Confirmar") } },
            dismissButton = { TextButton(onClick = { mostrarCalendarioFim = false }) { Text("Cancelar") } }
        ) { DatePicker(state = state) }
    }

}
