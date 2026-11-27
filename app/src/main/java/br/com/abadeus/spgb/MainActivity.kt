package br.com.abadeus.spgb

import android.annotation.SuppressLint
import android.os.Bundle
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.abadeus.spgb.data.AuthRepository
import br.com.abadeus.spgb.data.TokenManager
import br.com.abadeus.spgb.data.CatalogoRepository
import br.com.abadeus.spgb.data.PedidoRepository
import br.com.abadeus.spgb.data.PedidoApi
import br.com.abadeus.spgb.data.PagamentoRepository
import br.com.abadeus.spgb.data.PagamentoApi
import kotlinx.coroutines.launch
import br.com.abadeus.spgb.data.RetiradaRepository
import br.com.abadeus.spgb.data.RetiradaResponse
import br.com.abadeus.spgb.data.EventoApi
import br.com.abadeus.spgb.data.LoteApi
import br.com.abadeus.spgb.data.ProdutoLoteApi

private val Vinho = Color(0xFF76252C)
private val Vermelho = Color(0xFFB83B35)
private val Creme = Color(0xFFF4EBDD)
private val Grafite = Color(0xFF292522)
private val Verde = Color(0xFF39734A)

private data class Kit(
    val id: Int,
    val nome: String,
    val descricao: String,
    var preco: Double,
    var estoque: Int,
    val loteProdutoId: String? = null,
    val imagemUrl: String? = null
)

private data class Pedido(
    val codigo: String,
    val cliente: String,
    val telefone: String,
    val kit: String,
    val quantidade: Int,
    val total: Double,
    val pagamento: String,
    val status: String = "Aguardando pagamento",
    val id: String? = null
)

private fun statusPedidoLegivel(status: String): String = when (status.uppercase()) {
    "AGUARDANDO_PAGAMENTO" -> "Aguardando pagamento"
    "PAGO" -> "Pago"
    "EM_PREPARACAO" -> "Em preparação"
    "PRONTO" -> "Pronto para retirada"
    "RETIRADO" -> "Retirado"
    "CANCELADO" -> "Cancelado"
    else -> status
}

private fun PedidoApi.paraPedido(): Pedido = Pedido(
    codigo = codigo,
    cliente = nomeComprador ?: "Comprador",
    telefone = telefoneComprador ?: "",
    kit = produto ?: "Produto",
    quantidade = quantidade ?: 1,
    total = subtotal ?: valorTotal,
    pagamento = "Aguardando confirmação",
    status = statusPedidoLegivel(status),
    id = id
)


private const val PREFS_NAME = "sgpb_dados"
private const val KEY_KITS = "kits"
private const val KEY_PEDIDOS = "pedidos"
private fun salvarDados(context: Context, kits: List<Kit>, pedidos: List<Pedido>) {
    val kitsJson = JSONArray()
    kits.forEach { kit ->
        kitsJson.put(JSONObject().apply {
            put("id", kit.id)
            put("nome", kit.nome)
            put("descricao", kit.descricao)
            put("preco", kit.preco)
            put("estoque", kit.estoque)
        })
    }
    val pedidosJson = JSONArray()
    pedidos.forEach { pedido ->
        pedidosJson.put(JSONObject().apply {
            put("codigo", pedido.codigo)
            put("cliente", pedido.cliente)
            put("telefone", pedido.telefone)
            put("kit", pedido.kit)
            put("quantidade", pedido.quantidade)
            put("total", pedido.total)
            put("pagamento", pedido.pagamento)
            put("status", pedido.status)
            put("id", pedido.id)
        })
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        .putString(KEY_KITS, kitsJson.toString())
        .putString(KEY_PEDIDOS, pedidosJson.toString())
        .apply()
}

private fun carregarKits(context: Context): List<Kit> {
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_KITS, null)
        ?: return listOf(
            Kit(1, "Kit Individual", "1 porção de paella", 0.0, 100),
            Kit(2, "Kit Duplo", "2 porções de paella", 0.0, 60),
            Kit(3, "Kit Família", "4 porções de paella", 0.0, 40)
        )

    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            Kit(
                o.getInt("id"),
                o.getString("nome"),
                o.getString("descricao"),
                o.optDouble("preco", 0.0),
                o.optInt("estoque", 0)
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun carregarPedidos(context: Context): List<Pedido> {
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_PEDIDOS, null)
        ?: return emptyList()

    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            Pedido(
                o.getString("codigo"),
                o.getString("cliente"),
                o.getString("telefone"),
                o.getString("kit"),
                o.getInt("quantidade"),
                o.optDouble("total", 0.0),
                o.getString("pagamento"),
                o.optString("status", "Aguardando pagamento"),
                o.optString("id").takeIf { it.isNotBlank() }
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            var mostrarAbertura by remember { mutableStateOf(true) }

            if (mostrarAbertura) {
                TelaAbertura(onFinished = { mostrarAbertura = false })
            } else {
                SGPBApp()
            }
        }
    }
}

@SuppressLint("RememberReturnType")
@Composable
fun SGPBApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val tokenManager = remember { TokenManager(context.applicationContext) }
    val catalogoRepository = remember {
        CatalogoRepository(context.applicationContext)
    }
    val pedidoRepository = remember {
        PedidoRepository(context.applicationContext)
    }
    val pagamentoRepository = remember {
        PagamentoRepository(context.applicationContext)
    }
    val retiradaRepository = remember {
        RetiradaRepository(context.applicationContext)
    }
    val scope = rememberCoroutineScope()

    val kits = remember {
        mutableStateListOf<Kit>().apply { addAll(carregarKits(context)) }
    }
    val pedidos = remember {
        mutableStateListOf<Pedido>().apply { addAll(carregarPedidos(context)) }
    }

    val perfilSalvo = remember {
        if (tokenManager.obterToken().isNullOrBlank()) null
        else tokenManager.obterPerfil()
    }
    var perfilAutenticado by remember { mutableStateOf(perfilSalvo) }
    var tela by remember {
        mutableStateOf(
            when (perfilSalvo) {
                "ADMINISTRADOR" -> "admin"
                "ATENDENTE" -> "pagamentos"
                "RESPONSAVEL_RETIRADA" -> "retiradas"
                null -> "login"
                else -> "inicio"
            }
        )
    }
    var kitSelecionado by remember { mutableStateOf<Kit?>(null) }
    var quantidade by remember { mutableIntStateOf(1) }
    var nome by remember { mutableStateOf("") }
    var telefone by remember { mutableStateOf("") }
    var pagamento by remember { mutableStateOf("Pix (demonstrativo)") }
    var pedidoAtual by remember { mutableStateOf<Pedido?>(null) }
    var codigoBusca by remember { mutableStateOf("") }
    var mensagemAdmin by remember { mutableStateOf("") }
    var carregandoCatalogo by remember { mutableStateOf(false) }
    var imagemEventoDestaque by remember { mutableStateOf<String?>(null) }
    var erroCatalogo by remember { mutableStateOf("") }
    var enviandoPedido by remember { mutableStateOf(false) }
    var erroPedido by remember { mutableStateOf("") }
    var carregandoPedidos by remember { mutableStateOf(false) }
    var erroPedidos by remember { mutableStateOf("") }
    var retiradasPendentes by remember { mutableStateOf<List<RetiradaResponse>>(emptyList()) }
    var carregandoRetiradas by remember { mutableStateOf(false) }
    var erroRetiradas by remember { mutableStateOf("") }
    var mensagemRetirada by remember { mutableStateOf("") }
    var retiradaEmProcessamento by remember { mutableStateOf<String?>(null) }
    var pagamentos by remember { mutableStateOf<List<PagamentoApi>>(emptyList()) }
    var carregandoPagamentos by remember { mutableStateOf(false) }
    var erroPagamentos by remember { mutableStateOf("") }
    var mensagemPagamentos by remember { mutableStateOf("") }
    var pagamentoEmProcessamento by remember { mutableStateOf<String?>(null) }

    // Carrega todos os produtos de todos os eventos abertos e lotes ativos.
    // Assim o catálogo não fica limitado ao primeiro evento/lote encontrado.
    LaunchedEffect(perfilAutenticado) {
        if (perfilAutenticado != null && perfilAutenticado != "ADMINISTRADOR" && perfilAutenticado != "RESPONSAVEL_RETIRADA" && perfilAutenticado != "ATENDENTE") {
            carregandoCatalogo = true
            erroCatalogo = ""
            kits.clear()

            try {
                val eventosAbertos = catalogoRepository.listarEventos()
                    .filter { it.status.equals("ABERTO", ignoreCase = true) }
                imagemEventoDestaque = eventosAbertos.firstOrNull()?.imagemUrl

                val catalogo = mutableListOf<Kit>()
                eventosAbertos.forEach { evento ->
                    val lotesAtivos = catalogoRepository.listarLotes(evento.id)
                        .filter { it.ativo }

                    lotesAtivos.forEach { lote ->
                        val produtos = catalogoRepository.listarProdutosDoLote(lote.id)
                        produtos.forEach { produto ->
                            catalogo.add(
                                Kit(
                                    id = catalogo.size + 1,
                                    nome = produto.produto,
                                    descricao = listOfNotNull(
                                        evento.nome,
                                        lote.nome,
                                        produto.descricao
                                    ).joinToString(" • "),
                                    preco = produto.preco,
                                    estoque = produto.quantidadeDisponivel,
                                    loteProdutoId = produto.id,
                                    imagemUrl = produto.imagemUrl
                                )
                            )
                        }
                    }
                }

                kits.addAll(catalogo)
                if (kits.isEmpty()) {
                    erroCatalogo = "Não há produtos disponíveis em eventos abertos e lotes ativos."
                }
            } catch (e: Exception) {
                erroCatalogo = e.message
                    ?: "Não foi possível carregar o catálogo. Verifique a conexão com a API."
            } finally {
                carregandoCatalogo = false
            }
        }
    }

    // Comprador consulta seus pedidos; atendente consulta todos os pedidos.
    LaunchedEffect(tela, perfilAutenticado) {
        if (tela == "pedidos" &&
            perfilAutenticado != null &&
            perfilAutenticado != "ADMINISTRADOR" &&
            perfilAutenticado != "RESPONSAVEL_RETIRADA"
        ) {
            carregandoPedidos = true
            erroPedidos = ""
            try {
                val pedidosServidor = if (perfilAutenticado == "ATENDENTE") {
                    pedidoRepository.listarTodosPedidos()
                } else {
                    pedidoRepository.listarPedidos()
                }
                pedidos.clear()
                pedidos.addAll(pedidosServidor.map { it.paraPedido() })
            } catch (e: Exception) {
                erroPedidos = e.message ?: "Não foi possível consultar os pedidos."
            } finally {
                carregandoPedidos = false
            }
        }
    }

    // O responsável consulta somente as retiradas pendentes atribuídas ao seu perfil.
    LaunchedEffect(tela, perfilAutenticado) {
        if (tela == "retiradas" && perfilAutenticado == "RESPONSAVEL_RETIRADA") {
            carregandoRetiradas = true
            erroRetiradas = ""
            mensagemRetirada = ""
            try {
                retiradasPendentes = retiradaRepository.listarPendentes().getOrThrow()
            } catch (e: Exception) {
                erroRetiradas = e.message ?: "Não foi possível carregar as retiradas."
            } finally {
                carregandoRetiradas = false
            }
        }
    }

    // Administrador e atendente consultam os pagamentos pendentes no servidor.
    LaunchedEffect(tela, perfilAutenticado) {
        if (tela == "pagamentos" && perfilAutenticado in setOf("ADMINISTRADOR", "ATENDENTE")) {
            carregandoPagamentos = true
            erroPagamentos = ""
            mensagemPagamentos = ""
            try {
                pagamentos = pagamentoRepository.listarTodos()
            } catch (e: Exception) {
                erroPagamentos = e.message ?: "Não foi possível carregar os pagamentos."
            } finally {
                carregandoPagamentos = false
            }
        }
    }

    // O administrador consulta os pedidos diretamente no PostgreSQL ao abrir a gestão.
    LaunchedEffect(tela, perfilAutenticado) {
        if (tela == "admin" && perfilAutenticado == "ADMINISTRADOR") {
            mensagemAdmin = "Carregando pedidos..."
            try {
                val pedidosServidor = pedidoRepository.listarTodosPedidos()
                pedidos.clear()
                pedidos.addAll(pedidosServidor.map { it.paraPedido() })
                mensagemAdmin = "Pedidos atualizados."
            } catch (e: Exception) {
                mensagemAdmin = e.message ?: "Não foi possível carregar os pedidos do servidor."
            }
        }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Vinho,
            secondary = Vermelho,
            background = Creme,
            surface = Color.White,
            onSurface = Grafite,
            onBackground = Grafite,
            surfaceVariant = Color(0xFFEDE4D8),
            onSurfaceVariant = Grafite,
            outline = Vinho.copy(alpha = 0.28f)
        ),
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp),
            extraLarge = RoundedCornerShape(28.dp)
        )
    ) {
        val perfil = perfilAutenticado

        if (perfil == null) {
            when (tela) {
                "cadastro" -> TelaCadastro(
                    onVoltar = { tela = "login" }
                )

                else -> TelaLogin(
                    onLoginSuccess = { perfilRecebido ->
                        perfilAutenticado = perfilRecebido

                        tela = "inicio"
                    },
                    onCadastroClick = {
                        tela = "cadastro"
                    }
                )
            }
        } else {
            val ehAdministrador = perfil == "ADMINISTRADOR"
            val ehOrganizador = perfil == "ORGANIZADOR"
            val ehResponsavelRetirada = perfil == "RESPONSAVEL_RETIRADA"
            val ehAtendente = perfil == "ATENDENTE"
            val podeGerenciarEventos = ehAdministrador || ehOrganizador

            Scaffold(
                containerColor = Creme,
                topBar = {
                    TopAppBarSGPB(
                        mostrarGestao = ehAdministrador,
                        somenteRetirada = ehResponsavelRetirada,
                        somenteAtendente = ehAtendente,
                        mostrarPagamentos = ehAdministrador || ehAtendente,
                        mostrarEventos = ehOrganizador,
                        onHome = { tela = "inicio" },
                        onOrders = {
                            if (!ehResponsavelRetirada) tela = "pedidos"
                        },
                        onAdmin = { if (ehAdministrador) tela = "admin" },
                        onPayments = { if (ehAdministrador || ehAtendente) tela = "pagamentos" },
                        onEvents = { if (ehOrganizador) tela = "eventos" },
                        onRetiradas = { if (ehResponsavelRetirada) tela = "retiradas" },
                        onLogout = {
                            tokenManager.limparDados()
                            perfilAutenticado = null
                            tela = "login"
                            kitSelecionado = null
                            pedidoAtual = null
                        }
                    )
                }
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    when (tela) {
                        "inicio" -> TelaInicial(
                            onKits = { tela = "kits" },
                            onOrders = { tela = "pedidos" },
                            onAdmin = { if (ehAdministrador) tela = "admin" },
                            mostrarGestao = ehAdministrador,
                            onEvents = { if (podeGerenciarEventos) tela = "eventos" },
                            mostrarEventos = podeGerenciarEventos,
                            imagemEvento = imagemEventoDestaque,
                            perfil = perfil,
                            onPayments = { if (ehAtendente) tela = "pagamentos" },
                            onRetiradas = { if (ehResponsavelRetirada) tela = "retiradas" }
                        )

                        "kits" -> TelaCatalogoPorEvento(
                            repository = catalogoRepository,
                            onBack = { tela = "inicio" },
                            onSelecionarProduto = { kit ->
                                kitSelecionado = kit
                                quantidade = 1
                                tela = "detalhe"
                            }
                        )

                        "detalhe" -> kitSelecionado?.let { kit ->
                            TelaDetalheKit(
                                kit,
                                quantidade,
                                onQuantidade = { quantidade = it },
                                onBack = { tela = "kits" },
                                onAdd = { tela = "checkout" }
                            )
                        }

                        "checkout" -> kitSelecionado?.let { kit ->
                            TelaCheckout(
                                kit, quantidade, nome, { nome = it },
                                telefone, { telefone = it },
                                pagamento, { pagamento = it },
                                carregando = enviandoPedido,
                                erro = erroPedido,
                                onBack = { tela = "detalhe" }
                            ) {
                                if (!enviandoPedido) {
                                    scope.launch {
                                        enviandoPedido = true
                                        erroPedido = ""
                                        try {
                                            val loteProdutoId = kit.loteProdutoId
                                                ?: throw Exception("Este produto não está vinculado a um lote válido.")
                                            val resposta = pedidoRepository.criarPedido(
                                                loteProdutoId = loteProdutoId,
                                                quantidade = quantidade
                                            )
                                            val metodoApi = when (pagamento) {
                                                "Pix (demonstrativo)" -> "PIX"
                                                "Pagamento presencial" -> "DINHEIRO"
                                                else -> "OUTRO"
                                            }
                                            val pagamentoResumo = try {
                                                val pagamentoCriado = pagamentoRepository.cadastrar(
                                                    resposta.pedido.id,
                                                    metodoApi
                                                )
                                                "$pagamento • ${
                                                    pagamentoCriado.status.lowercase()
                                                        .replaceFirstChar { it.uppercase() }
                                                }"
                                            } catch (erroPagamento: Exception) {
                                                "$pagamento • aguardando registro pela organização"
                                            }

                                            val novo = Pedido(
                                                codigo = resposta.pedido.codigo,
                                                cliente = resposta.pedido.nomeComprador
                                                    ?: nome.trim(),
                                                telefone = resposta.pedido.telefoneComprador
                                                    ?: telefone.trim(),
                                                kit = resposta.produto,
                                                quantidade = resposta.quantidade,
                                                total = resposta.subtotal,
                                                pagamento = pagamentoResumo,
                                                status = statusPedidoLegivel(resposta.pedido.status),
                                                id = resposta.pedido.id
                                            )
                                            pedidos.add(0, novo)
                                            pedidoAtual = novo
                                            kits.find { it.id == kit.id }?.let {
                                                it.estoque =
                                                    (it.estoque - quantidade).coerceAtLeast(0)
                                            }
                                            salvarDados(context, kits, pedidos)
                                            tela = "confirmacao"
                                        } catch (e: Exception) {
                                            erroPedido =
                                                e.message ?: "Não foi possível registrar o pedido."
                                        } finally {
                                            enviandoPedido = false
                                        }
                                    }
                                }
                            }
                        }

                        "confirmacao" -> pedidoAtual?.let {
                            TelaConfirmacao(
                                it,
                                onHome = { tela = "inicio" },
                                onOrders = { tela = "pedidos" }
                            )
                        }

                        "pedidos" -> TelaPedidos(
                            pedidos = pedidos,
                            carregando = carregandoPedidos,
                            erro = erroPedidos,
                            onRetry = {
                                scope.launch {
                                    carregandoPedidos = true
                                    erroPedidos = ""
                                    try {
                                        val pedidosServidor = if (ehAtendente) {
                                            pedidoRepository.listarTodosPedidos()
                                        } else {
                                            pedidoRepository.listarPedidos()
                                        }
                                        pedidos.clear()
                                        pedidos.addAll(pedidosServidor.map { it.paraPedido() })
                                    } catch (e: Exception) {
                                        erroPedidos = e.message ?: "Não foi possível consultar seus pedidos."
                                    } finally {
                                        carregandoPedidos = false
                                    }
                                }
                            },
                            onBack = { tela = if (ehAdministrador) "admin" else "inicio" },
                            onOpen = { pedidoAtual = it; tela = "pedido" }
                        )

                        "pedido" -> pedidoAtual?.let {
                            TelaPedido(it, onBack = { tela = "pedidos" })
                        }

                        "pagamentos" -> {
                            if (ehAdministrador || ehAtendente) {
                                TelaAtendentePagamentos(
                                    pagamentos = pagamentos,
                                    carregando = carregandoPagamentos,
                                    erro = erroPagamentos,
                                    mensagem = mensagemPagamentos,
                                    emProcessamento = pagamentoEmProcessamento,
                                    onAtualizar = {
                                        scope.launch {
                                            carregandoPagamentos = true
                                            erroPagamentos = ""
                                            try {
                                                pagamentos = pagamentoRepository.listarTodos()
                                            } catch (e: Exception) {
                                                erroPagamentos = e.message ?: "Não foi possível atualizar os pagamentos."
                                            } finally {
                                                carregandoPagamentos = false
                                            }
                                        }
                                    },
                                    onAtualizarStatus = { pagamento, status ->
                                        scope.launch {
                                            pagamentoEmProcessamento = pagamento.id
                                            erroPagamentos = ""
                                            mensagemPagamentos = ""
                                            try {
                                                mensagemPagamentos = pagamentoRepository.atualizarStatus(pagamento.id, status)
                                                pagamentos = pagamentoRepository.listarTodos()
                                            } catch (e: Exception) {
                                                erroPagamentos = e.message ?: "Não foi possível atualizar o pagamento."
                                            } finally {
                                                pagamentoEmProcessamento = null
                                            }
                                        }
                                    },
                                    onVoltar = { tela = if (ehAdministrador) "admin" else "pagamentos" }
                                )
                            } else {
                                tela = if (ehResponsavelRetirada) "retiradas" else "inicio"
                            }
                        }

                        "usuarios" -> {
                            if (ehAdministrador) {
                                TelaGerenciarUsuarios(
                                    onVoltar = { tela = "admin" }
                                )
                            } else {
                                tela = "inicio"
                            }
                        }

                        "eventos" -> {
                            if (podeGerenciarEventos) {
                                TelaEventos(
                                    repository = catalogoRepository,
                                    onVoltar = {
                                        tela = if (ehAdministrador) "admin" else "inicio"
                                    }
                                )
                            } else {
                                tela = "inicio"
                            }
                        }

                        "retiradas" -> {
                            if (ehResponsavelRetirada) {
                                TelaResponsavelRetirada(
                                    retiradas = retiradasPendentes,
                                    carregando = carregandoRetiradas,
                                    erro = erroRetiradas,
                                    mensagem = mensagemRetirada,
                                    emProcessamento = retiradaEmProcessamento,
                                    onAtualizar = {
                                        scope.launch {
                                            carregandoRetiradas = true
                                            erroRetiradas = ""
                                            try {
                                                retiradasPendentes = retiradaRepository.listarPendentes().getOrThrow()
                                            } catch (e: Exception) {
                                                erroRetiradas = e.message ?: "Não foi possível atualizar as retiradas."
                                            } finally {
                                                carregandoRetiradas = false
                                            }
                                        }
                                    },
                                    onConfirmar = { retirada ->
                                        scope.launch {
                                            retiradaEmProcessamento = retirada.id
                                            mensagemRetirada = ""
                                            erroRetiradas = ""
                                            try {
                                                mensagemRetirada = retiradaRepository.confirmarRetirada(retirada.id).getOrThrow()
                                                retiradasPendentes = retiradaRepository.listarPendentes().getOrThrow()
                                            } catch (e: Exception) {
                                                erroRetiradas = e.message ?: "Não foi possível confirmar a retirada."
                                            } finally {
                                                retiradaEmProcessamento = null
                                            }
                                        }
                                    }
                                )
                            } else {
                                tela = if (ehAdministrador) "admin" else "inicio"
                            }
                        }

                        "admin" -> {
                            if (ehAdministrador) {
                                TelaAdmin(
                                    kits,
                                    pedidos,
                                    codigoBusca,
                                    { codigoBusca = it },
                                    mensagemAdmin,
                                    onStockChanged = {
                                        salvarDados(context, kits, pedidos)
                                    },
                                    onValidate = {
                                        val pedidoEncontrado = pedidos.firstOrNull {
                                            it.codigo.equals(codigoBusca.trim(), ignoreCase = true)
                                        }

                                        if (codigoBusca.isBlank()) {
                                            mensagemAdmin = "Informe o código do pedido."
                                        } else if (pedidoEncontrado == null) {
                                            mensagemAdmin = "Pedido não encontrado."
                                        } else if (pedidoEncontrado.id.isNullOrBlank()) {
                                            mensagemAdmin = "Este pedido não possui identificador válido no servidor. Atualize a lista."
                                        } else if (pedidoEncontrado.status !in listOf("Pago", "Pronto para retirada")) {
                                            mensagemAdmin = "Somente pedidos pagos ou prontos podem ser marcados como retirados."
                                        } else {
                                            scope.launch {
                                                try {
                                                    pedidoRepository.atualizarStatus(
                                                        pedidoEncontrado.id,
                                                        "RETIRADO"
                                                    )
                                                    val pedidosServidor = pedidoRepository.listarTodosPedidos()
                                                    pedidos.clear()
                                                    pedidos.addAll(pedidosServidor.map { it.paraPedido() })
                                                    mensagemAdmin = "Retirada confirmada para ${pedidoEncontrado.cliente}."
                                                    codigoBusca = ""
                                                } catch (e: Exception) {
                                                    mensagemAdmin = e.message
                                                        ?: "Não foi possível confirmar a retirada."
                                                }
                                            }
                                        }
                                    },
                                    onStatus = { p, status ->
                                        scope.launch {
                                            try {
                                                val idPedido = p.id
                                                    ?: throw Exception("Pedido sem identificador do servidor.")
                                                pedidoRepository.atualizarStatus(idPedido, status)
                                                val pedidosServidor = pedidoRepository.listarTodosPedidos()
                                                pedidos.clear()
                                                pedidos.addAll(pedidosServidor.map { it.paraPedido() })
                                                mensagemAdmin = "Status do pedido ${p.codigo} atualizado com sucesso."
                                            } catch (e: Exception) {
                                                mensagemAdmin = e.message
                                                    ?: "Não foi possível atualizar o status."
                                            }
                                        }
                                    },
                                    onBack = { tela = "admin" },
                                    onUsers = { tela = "usuarios" },
                                    onEvents = { tela = "eventos" }
                                )
                            } else {
                                tela = "inicio"
                            }
                        }

                        else -> tela = "inicio"
                    }
                }
            }
        }
    }
}

@Composable
private fun TelaLogin(
    onLoginSuccess: (String) -> Unit,
    onCadastroClick: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val authRepository = remember { AuthRepository(context.applicationContext) }

    var identificador by remember { mutableStateOf("") }
    var senha by remember { mutableStateOf("") }
    var carregando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf("") }
    var mostrarSenha by remember { mutableStateOf(false) }

    // Estados da recuperação de senha
    var mostrarRecuperacao by remember { mutableStateOf(false) }
    var emailRecuperacao by remember { mutableStateOf("") }
    var codigoRecuperacao by remember { mutableStateOf("") }
    var novaSenhaRecuperacao by remember { mutableStateOf("") }
    var mensagemRecuperacao by remember { mutableStateOf("") }
    var erroRecuperacao by remember { mutableStateOf("") }
    var enviandoRecuperacao by remember { mutableStateOf(false) }
    var codigoEnviado by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Creme)
            .padding(horizontal = 22.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    modifier = Modifier.size(78.dp),
                    shape = RoundedCornerShape(23.dp),
                    color = Vinho
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "A",
                            color = Creme,
                            fontSize = 43.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Text(
                    text = "PAELLA BENEFICENTE",
                    color = Vinho,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.2.sp
                )

                Text(
                    text = "Bem-vindo à ABADEUS",
                    color = Grafite,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Entre com sua conta para continuar.",
                    color = Grafite.copy(alpha = 0.75f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = identificador,
                    onValueChange = {
                        identificador = it
                        erro = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("E-mail ou usuário") },
                    placeholder = { Text("Digite seu e-mail ou usuário") },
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
                    placeholder = { Text("Digite sua senha") },
                    singleLine = true,
                    enabled = !carregando,
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = if (mostrarSenha) {
                        androidx.compose.ui.text.input.VisualTransformation.None
                    } else {
                        androidx.compose.ui.text.input.PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        TextButton(
                            onClick = { mostrarSenha = !mostrarSenha },
                            enabled = !carregando
                        ) {
                            Text(
                                text = if (mostrarSenha) "Ocultar" else "Mostrar",
                                color = Vinho,
                                fontSize = 12.sp
                            )
                        }
                    }
                )

                if (erro.isNotBlank()) {
                    Text(
                        text = erro,
                        color = Vermelho,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = {
                        erro = ""
                        when {
                            identificador.isBlank() -> {
                                erro = "Informe seu e-mail ou usuário."
                            }
                            senha.isBlank() -> {
                                erro = "Informe sua senha."
                            }
                            else -> {
                                carregando = true
                                scope.launch {
                                    try {
                                        val resposta = authRepository.login(
                                            identificador.trim(),
                                            senha
                                        )
                                        val perfil = resposta.usuario.perfil
                                            .trim()
                                            .uppercase(java.util.Locale.ROOT)

                                        val perfisPermitidos = setOf(
                                            "ADMINISTRADOR",
                                            "COMPRADOR",
                                            "ORGANIZADOR",
                                            "ATENDENTE",
                                            "RESPONSAVEL_RETIRADA"
                                        )

                                        if (perfil in perfisPermitidos) {
                                            onLoginSuccess(perfil)
                                        } else {
                                            TokenManager(context.applicationContext).limparDados()
                                            erro = "Este perfil não possui acesso ao aplicativo."
                                        }
                                    } catch (e: Exception) {
                                        erro = "Não foi possível entrar. Confira seus dados e a conexão com o servidor."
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
                        containerColor = Vinho,
                        disabledContainerColor = Vinho.copy(alpha = 0.55f)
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
                            text = "Entrar",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }

                OutlinedButton(
                    onClick = onCadastroClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    enabled = !carregando,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Vinho)
                ) {
                    Text(
                        text = "Criar minha conta",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                TextButton(
                    onClick = {
                        mostrarRecuperacao = true
                        emailRecuperacao = identificador
                        mensagemRecuperacao = ""
                        erroRecuperacao = ""
                        codigoRecuperacao = ""
                        novaSenhaRecuperacao = ""
                        codigoEnviado = false
                    },
                    enabled = !carregando
                ) {
                    Text(
                        text = "Esqueci minha senha",
                        color = Vinho,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "Acesso protegido pela autenticação do sistema.",
                    color = Grafite.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (mostrarRecuperacao) {
            AlertDialog(
                onDismissRequest = {
                    if (!enviandoRecuperacao) mostrarRecuperacao = false
                },
                title = {
                    Text(
                        "Recuperar senha",
                        color = Vinho,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (codigoEnviado) {
                                "Digite o código recebido no e-mail e escolha uma nova senha."
                            } else {
                                "Informe seu e-mail cadastrado para receber o código de recuperação."
                            },
                            color = Grafite
                        )

                        OutlinedTextField(
                            value = emailRecuperacao,
                            onValueChange = { emailRecuperacao = it },
                            label = { Text("E-mail") },
                            singleLine = true,
                            enabled = !enviandoRecuperacao,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (codigoEnviado) {
                            OutlinedTextField(
                                value = codigoRecuperacao,
                                onValueChange = {
                                    codigoRecuperacao = it.filter(Char::isDigit).take(6)
                                },
                                label = { Text("Código de 6 dígitos") },
                                singleLine = true,
                                enabled = !enviandoRecuperacao,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = novaSenhaRecuperacao,
                                onValueChange = { novaSenhaRecuperacao = it },
                                label = { Text("Nova senha (mínimo 8 caracteres)") },
                                singleLine = true,
                                enabled = !enviandoRecuperacao,
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (mensagemRecuperacao.isNotBlank()) {
                            Text(mensagemRecuperacao, color = Verde)
                        }

                        if (erroRecuperacao.isNotBlank()) {
                            Text(erroRecuperacao, color = Vermelho)
                        }

                        if (enviandoRecuperacao) {
                            CircularProgressIndicator(
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                                color = Vinho
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !enviandoRecuperacao,
                        onClick = {
                            erroRecuperacao = ""
                            mensagemRecuperacao = ""

                            when {
                                emailRecuperacao.isBlank() -> {
                                    erroRecuperacao = "Informe seu e-mail."
                                }
                                !codigoEnviado -> {
                                    enviandoRecuperacao = true
                                    scope.launch {
                                        try {
                                            val resposta = authRepository.recuperarSenha(
                                                emailRecuperacao.trim()
                                            )
                                            mensagemRecuperacao = resposta.mensagem
                                            codigoEnviado = true
                                        } catch (e: Exception) {
                                            erroRecuperacao = "Não foi possível solicitar o código. Confira o e-mail e tente novamente."
                                        } finally {
                                            enviandoRecuperacao = false
                                        }
                                    }
                                }
                                codigoRecuperacao.length != 6 -> {
                                    erroRecuperacao = "Informe o código de 6 dígitos."
                                }
                                novaSenhaRecuperacao.length < 8 -> {
                                    erroRecuperacao = "A nova senha deve ter pelo menos 8 caracteres."
                                }
                                else -> {
                                    enviandoRecuperacao = true
                                    scope.launch {
                                        try {
                                            val resposta = authRepository.redefinirSenha(
                                                email = emailRecuperacao.trim(),
                                                codigo = codigoRecuperacao,
                                                novaSenha = novaSenhaRecuperacao
                                            )
                                            mensagemRecuperacao = resposta.mensagem
                                            senha = ""
                                            identificador = emailRecuperacao.trim()
                                            mostrarRecuperacao = false
                                        } catch (e: Exception) {
                                            erroRecuperacao = "Código inválido ou expirado. Confira o código e tente novamente."
                                        } finally {
                                            enviandoRecuperacao = false
                                        }
                                    }
                                }
                            }
                        }
                    ) {
                        Text(
                            if (codigoEnviado) "Redefinir senha" else "Enviar código",
                            color = Vinho
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { mostrarRecuperacao = false },
                        enabled = !enviandoRecuperacao
                    ) {
                        Text("Cancelar", color = Vinho)
                    }
                },
                containerColor = Color.White
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopAppBarSGPB(
    mostrarGestao: Boolean,
    somenteRetirada: Boolean = false,
    somenteAtendente: Boolean = false,
    mostrarPagamentos: Boolean = false,
    mostrarEventos: Boolean = false,
    onHome: () -> Unit,
    onOrders: () -> Unit,
    onAdmin: () -> Unit,
    onPayments: () -> Unit,
    onEvents: () -> Unit,
    onRetiradas: () -> Unit,
    onLogout: () -> Unit
) {
    TopAppBar(
        title = {
            Column {
                Text("SGPB", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                Text(
                    "ABADEUS • PAELLA BENEFICENTE",
                    color = Creme,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp
                )
            }
        },
        actions = {
            TextButton(onClick = onHome) { Text("Início", color = Color.White) }
            when {
                somenteRetirada -> TextButton(onClick = onRetiradas) { Text("Retiradas", color = Creme) }
                somenteAtendente -> {
                    TextButton(onClick = onOrders) { Text("Pedidos", color = Color.White) }
                    TextButton(onClick = onPayments) { Text("Pagamentos", color = Creme) }
                }
                mostrarEventos -> TextButton(onClick = onEvents) { Text("Gerenciar Eventos", color = Creme) }
                else -> TextButton(onClick = onOrders) { Text("Pedidos", color = Color.White) }
            }
            if (mostrarGestao) {
                TextButton(onClick = onAdmin) { Text("Gestão", color = Creme) }
            }
            if (mostrarPagamentos && !somenteAtendente) {
                TextButton(onClick = onPayments) { Text("Pagamentos", color = Creme) }
            }
            TextButton(onClick = onLogout) { Text("Sair", color = Creme) }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Vinho)
    )
}

@Composable
private fun LogoPaella() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(54.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("♥", color = Creme, fontSize = 49.sp)
            Text(
                "♥",
                color = Vinho,
                fontSize = 19.sp,
                modifier = Modifier.offset(y = 5.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                "Paella Beneficente",
                color = Creme,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 23.sp
            )
            Text(
                "ABADEUS",
                color = Creme,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp
            )
        }
    }
}

@Composable
private fun TelaInicial(
    onKits: () -> Unit,
    onOrders: () -> Unit,
    onAdmin: () -> Unit,
    mostrarGestao: Boolean = true,
    onEvents: () -> Unit,
    mostrarEventos: Boolean = false,
    imagemEvento: String? = null,
    perfil: String = "COMPRADOR",
    onPayments: () -> Unit = {},
    onRetiradas: () -> Unit = {}
) {
    Column(Modifier.fillMaxSize().background(Creme).padding(20.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Vinho)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.paella_home),
                    contentDescription = "Paella Beneficente ABADEUS",
                    modifier = Modifier.fillMaxWidth().height(170.dp),
                    contentScale = ContentScale.Crop
                )
                LogoPaella()
                Text(
                    when (perfil) {
                        "ADMINISTRADOR" -> "PAINEL ADMINISTRATIVO"
                        "ORGANIZADOR" -> "GESTÃO DE EVENTOS"
                        "ATENDENTE" -> "ATENDIMENTO"
                        "RESPONSAVEL_RETIRADA" -> "OPERAÇÃO DE RETIRADAS"
                        else -> "EVENTO BENEFICENTE"
                    },
                    color = Creme, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.5.sp
                )
                Text(
                    when (perfil) {
                        "ADMINISTRADOR" -> "Bem-vindo à gestão da Paella Beneficente ABADEUS. Acompanhe e organize as atividades do sistema."
                        "ORGANIZADOR" -> "Organize eventos, lotes e produtos e acompanhe a preparação da ação beneficente."
                        "ATENDENTE" -> "Acompanhe os pagamentos e mantenha o atendimento aos participantes organizado."
                        "RESPONSAVEL_RETIRADA" -> "Consulte as retiradas pendentes e confirme a entrega dos pedidos com agilidade."
                        else -> "Um gesto de solidariedade transforma vidas. Participe e contribua com a ABADEUS."
                    }, color = Creme, fontSize = 15.sp, lineHeight = 22.sp
                )
                when (perfil) {
                    "ADMINISTRADOR" -> Button(onClick = onAdmin, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Creme, contentColor = Vinho), shape = RoundedCornerShape(14.dp)) { Text("Acessar gestão", fontWeight = FontWeight.Bold) }
                    "ORGANIZADOR" -> Button(onClick = onEvents, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Creme, contentColor = Vinho), shape = RoundedCornerShape(14.dp)) { Text("Gerenciar eventos", fontWeight = FontWeight.Bold) }
                    "ATENDENTE" -> Button(onClick = onPayments, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Creme, contentColor = Vinho), shape = RoundedCornerShape(14.dp)) { Text("Acessar pagamentos", fontWeight = FontWeight.Bold) }
                    "RESPONSAVEL_RETIRADA" -> Button(onClick = onRetiradas, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Creme, contentColor = Vinho), shape = RoundedCornerShape(14.dp)) { Text("Acessar retiradas", fontWeight = FontWeight.Bold) }
                    else -> Button(onClick = onKits, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Creme, contentColor = Vinho), shape = RoundedCornerShape(14.dp)) { Text("Conhecer os kits", fontWeight = FontWeight.Bold) }
                }
            }
        }
        if (perfil == "COMPRADOR") {
            Text("Como participar?", color = Grafite, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Etapa("01", "Escolha seu kit", "Confira as opções e selecione a quantidade desejada.")
                    HorizontalDivider(color = Creme)
                    Etapa("02", "Faça seu pedido", "Informe seus dados e escolha uma forma de pagamento.")
                    HorizontalDivider(color = Creme)
                    Etapa("03", "Apresente seu código", "Use a confirmação do pedido para identificar sua retirada.")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onOrders, modifier = Modifier.weight(1f)) { Text("Meus pedidos") }
            }
        }
        if (mostrarEventos && perfil == "COMPRADOR") {
            Button(
                onClick = onEvents,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Vinho),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Gerenciar eventos", fontWeight = FontWeight.Bold)
            }
        }
        if (perfil != "COMPRADOR") {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Área de trabalho", color = Vinho, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(
                        when (perfil) {
                            "ADMINISTRADOR" -> "Use Gestão para administrar o sistema, eventos e usuários."
                            "ORGANIZADOR" -> "Use Gerenciar Eventos para administrar os eventos sob sua responsabilidade."
                            "ATENDENTE" -> "Use Pagamentos para consultar e atualizar os pagamentos dos pedidos."
                            else -> "Use Retiradas para localizar pedidos e confirmar as entregas."
                        }, color = Grafite, fontSize = 14.sp, lineHeight = 20.sp
                    )
                }
            }
        }
        Text("Solidariedade que transforma vidas.", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Vinho, fontWeight = FontWeight.SemiBold)
        Text("ABADEUS • Sistema de Gestão da Paella Beneficente", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Grafite, fontSize = 10.sp)
    }
}


@Composable
private fun Etapa(numero: String, titulo: String, descricao: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = Creme, shape = RoundedCornerShape(12.dp)) { Text(numero, Modifier.padding(horizontal = 12.dp, vertical = 9.dp), color = Vinho, fontWeight = FontWeight.Bold) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(titulo, color = Vinho, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(descricao, color = Grafite, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun TelaCatalogoPorEvento(
    repository: CatalogoRepository,
    onBack: () -> Unit,
    onSelecionarProduto: (Kit) -> Unit
) {
    val scope = rememberCoroutineScope()
    var eventos by remember { mutableStateOf<List<EventoApi>>(emptyList()) }
    var lotes by remember { mutableStateOf<List<LoteApi>>(emptyList()) }
    var produtos by remember { mutableStateOf<List<ProdutoLoteApi>>(emptyList()) }
    var eventoSelecionado by remember { mutableStateOf<EventoApi?>(null) }
    var loteSelecionado by remember { mutableStateOf<LoteApi?>(null) }
    var carregando by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        carregando = true
        try {
            eventos = repository.listarEventos().filter { it.status.equals("ABERTO", true) }
            erro = if (eventos.isEmpty()) "Não há eventos disponíveis no momento." else ""
        } catch (e: Exception) {
            erro = e.message ?: "Não foi possível carregar os eventos."
        } finally { carregando = false }
    }

    Column(Modifier.fillMaxSize().background(Creme).padding(16.dp)) {
        when {
            carregando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Vinho)
            }
            erro.isNotBlank() -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(erro, color = Grafite, textAlign = TextAlign.Center)
                TextButton(onClick = {
                    scope.launch {
                        carregando = true
                        try { eventos = repository.listarEventos().filter { it.status.equals("ABERTO", true) }; erro = if (eventos.isEmpty()) "Não há eventos disponíveis no momento." else "" }
                        catch (e: Exception) { erro = e.message ?: "Não foi possível carregar os eventos." }
                        finally { carregando = false }
                    }
                }) { Text("Tentar novamente", color = Vinho) }
            }
            eventoSelecionado == null -> {
                Text("Eventos disponíveis", color = Vinho, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Escolha um evento para consultar seus lotes e produtos.", color = Grafite)
                Spacer(Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(eventos, key = { it.id }) { evento ->
                        Card(onClick = {
                            scope.launch {
                                carregando = true
                                try { eventoSelecionado = evento; lotes = repository.listarLotes(evento.id); loteSelecionado = null; produtos = emptyList(); erro = "" }
                                catch (e: Exception) { erro = e.message ?: "Não foi possível carregar os lotes." }
                                finally { carregando = false }
                            }
                        }, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                decodificarImagem(evento.imagemUrl)?.let { foto -> Image(foto, "Foto do evento ${evento.nome}", Modifier.fillMaxWidth().height(150.dp), contentScale = ContentScale.Crop) }
                                Text(evento.nome, color = Vinho, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                evento.descricao?.takeIf { it.isNotBlank() }?.let { Text(it, color = Grafite) }
                                Text(listOfNotNull(evento.dataEvento, evento.local).joinToString(" • "), color = Grafite, fontSize = 12.sp)
                                Text("Ver lotes", color = Vinho, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                TextButton(onClick = onBack) { Text("Voltar") }
            }
            loteSelecionado == null -> {
                Text(eventoSelecionado?.nome.orEmpty(), color = Vinho, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Lotes disponíveis", color = Grafite)
                Spacer(Modifier.height(10.dp))
                if (lotes.isEmpty()) Text("Este evento ainda não possui lotes disponíveis.", color = Grafite)
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(lotes.filter { it.ativo }, key = { it.id }) { lote ->
                        Card(onClick = {
                            scope.launch {
                                carregando = true
                                try { loteSelecionado = lote; produtos = repository.listarProdutosDoLote(lote.id); erro = "" }
                                catch (e: Exception) { erro = e.message ?: "Não foi possível carregar os produtos." }
                                finally { carregando = false }
                            }
                        }, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.padding(16.dp)) {
                                Text(lote.nome, color = Vinho, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text("Período: ${lote.dataInicio ?: "-"} até ${lote.dataFim ?: "-"}", color = Grafite, fontSize = 12.sp)
                                Text("Ver produtos", color = Vinho, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                TextButton(onClick = { eventoSelecionado = null; lotes = emptyList() }) { Text("Voltar aos eventos") }
            }
            else -> {
                Text(eventoSelecionado?.nome.orEmpty(), color = Vinho, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(loteSelecionado?.nome.orEmpty(), color = Grafite, fontSize = 16.sp)
                Spacer(Modifier.height(10.dp))
                if (produtos.isEmpty()) Text("Este lote ainda não possui produtos disponíveis.", color = Grafite)
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(produtos, key = { it.id }) { produto ->
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(produto.produto, color = Vinho, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                produto.descricao?.takeIf { it.isNotBlank() }?.let { Text(it, color = Grafite) }
                                Text(moeda(produto.preco), color = Vinho, fontWeight = FontWeight.Bold)
                                Text("Disponíveis: ${produto.quantidadeDisponivel}", color = Grafite, fontSize = 12.sp)
                                Button(onClick = {
                                    onSelecionarProduto(Kit(produtos.indexOf(produto) + 1, produto.produto, listOfNotNull(eventoSelecionado?.nome, loteSelecionado?.nome, produto.descricao).joinToString(" • "), produto.preco, produto.quantidadeDisponivel, produto.id, null))
                                }, enabled = produto.quantidadeDisponivel > 0, colors = ButtonDefaults.buttonColors(containerColor = Vinho)) { Text("Selecionar") }
                            }
                        }
                    }
                }
                TextButton(onClick = { loteSelecionado = null; produtos = emptyList() }) { Text("Voltar aos lotes") }
            }
        }
    }
}

@Composable
private fun TelaKits(
    kits: List<Kit>,
    carregando: Boolean,
    erro: String,
    onBack: () -> Unit,
    onSelect: (Kit) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        TituloSecao("Nossos produtos", "Escolha o produto disponível para participar do evento.")
        Text("Preços e estoques consultados diretamente no sistema do evento.", color = Grafite, fontSize = 12.sp, lineHeight = 17.sp)
        Spacer(Modifier.height(12.dp))

        if (carregando) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = Vinho)
                    Text("Carregando produtos...", color = Grafite)
                }
            }
        } else if (erro.isNotBlank()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(erro, color = Vermelho, textAlign = TextAlign.Center)
            }
        } else if (kits.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                EmptyState("Nenhum produto disponível", "Ainda não há produtos disponíveis para este evento.")
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                items(kits, key = { it.id }) { kit ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val fotoKit = remember(kit.imagemUrl) { decodificarImagem(kit.imagemUrl) }
                            if (fotoKit != null) {
                                Image(
                                    bitmap = fotoKit,
                                    contentDescription = "Foto de ${kit.nome}",
                                    modifier = Modifier.fillMaxWidth().height(160.dp),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Text(kit.nome, color = Vinho, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text(kit.descricao, color = Grafite)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(if (kit.preco > 0) moeda(kit.preco) else "Preço a definir", color = Vinho, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Text("Disponíveis: ${kit.estoque}", color = Grafite, fontSize = 12.sp)
                                }
                                Button(onClick = { onSelect(kit) }, enabled = kit.estoque > 0) { Text("Selecionar") }
                            }
                        }
                    }
                }
            }
        }
        TextButton(onClick = onBack) { Text("Voltar") }
    }
}

@Composable
private fun TelaDetalheKit(kit: Kit, quantidade: Int, onQuantidade: (Int) -> Unit, onBack: () -> Unit, onAdd: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TituloSecao(kit.nome, kit.descricao)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val fotoKit = remember(kit.imagemUrl) { decodificarImagem(kit.imagemUrl) }
                if (fotoKit != null) {
                    Image(
                        bitmap = fotoKit,
                        contentDescription = "Foto de ${kit.nome}",
                        modifier = Modifier.fillMaxWidth().height(190.dp),
                        contentScale = ContentScale.Crop
                    )
                }
                Text("Quantidade", color = Grafite, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    OutlinedButton(onClick = { onQuantidade((quantidade - 1).coerceAtLeast(1)) }, enabled = quantidade > 1) { Text("−") }
                    Text("$quantidade", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Vinho)
                    OutlinedButton(onClick = { onQuantidade((quantidade + 1).coerceAtMost(kit.estoque)) }, enabled = quantidade < kit.estoque) { Text("+") }
                }
                HorizontalDivider(color = Creme)
                Text("Valor unitário: ${if (kit.preco > 0) moeda(kit.preco) else "A definir"}", color = Grafite)
                Text("Subtotal: ${if (kit.preco > 0) moeda(kit.preco * quantidade) else "A definir"}", color = Vinho, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text("O preço demonstrativo precisa ser atualizado com o valor oficial antes da publicação.", color = Vermelho, fontSize = 12.sp)
            }
        }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth(), enabled = kit.estoque > 0) { Text("Continuar com o pedido") }
        TextButton(onClick = onBack) { Text("Voltar aos kits") }
    }
}

@Composable
private fun TelaCheckout(kit: Kit, quantidade: Int, nome: String, onNome: (String) -> Unit, telefone: String, onTelefone: (String) -> Unit, pagamento: String, onPagamento: (String) -> Unit, carregando: Boolean, erro: String, onBack: () -> Unit, onFinish: () -> Unit) {
    val total = kit.preco * quantidade
    val dadosValidos = nome.isNotBlank()
    Column(Modifier.fillMaxSize().padding(18.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        TituloSecao("Finalizar pedido", "Preencha seus dados para registrar a solicitação.")
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(kit.nome, color = Vinho, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Quantidade: $quantidade", color = Grafite)
                Text("Total: ${if (kit.preco > 0) moeda(total) else "Preço a definir"}", color = Vinho, fontWeight = FontWeight.Bold)
            }
        }
        Text("Dados do comprador", color = Grafite, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        OutlinedTextField(value = nome, onValueChange = onNome, modifier = Modifier.fillMaxWidth(), label = { Text("Nome completo") }, singleLine = true)
        OutlinedTextField(value = telefone, onValueChange = { onTelefone(it.filter(Char::isDigit).take(11)) }, modifier = Modifier.fillMaxWidth(), label = { Text("Telefone / WhatsApp (opcional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
        Text("Forma de pagamento", color = Grafite, fontWeight = FontWeight.Bold)
        listOf("Pix (demonstrativo)", "Pagamento presencial", "A combinar").forEach { opcao ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = pagamento == opcao, onClick = { onPagamento(opcao) })
                Text(opcao, color = Grafite)
            }
        }
        Text("O pedido será registrado no servidor. O aplicativo ainda não realiza cobrança nem confirma pagamento.", color = Vermelho, fontSize = 12.sp, lineHeight = 17.sp)
        if (erro.isNotBlank()) {
            Text(erro, color = Vermelho, fontSize = 13.sp)
        }
        Button(onClick = onFinish, enabled = dadosValidos && kit.estoque >= quantidade && !carregando && kit.loteProdutoId != null, modifier = Modifier.fillMaxWidth()) {
            if (carregando) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Text("Registrar pedido")
            }
        }
        TextButton(onClick = onBack) { Text("Voltar") }
    }
}

@Composable
private fun TelaConfirmacao(pedido: Pedido, onHome: () -> Unit, onOrders: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Spacer(Modifier.height(12.dp))
        Text("Pedido registrado!", color = Verde, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Guarde o código abaixo para consultar seu pedido.", color = Grafite, textAlign = TextAlign.Center)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QrDemonstrativo(pedido.codigo)
                Text(pedido.codigo, color = Vinho, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Identificador demonstrativo — não é um QR Code validável.", color = Vermelho, fontSize = 11.sp, textAlign = TextAlign.Center)
                HorizontalDivider(color = Creme)
                ResumoPedido(pedido)
            }
        }
        Button(onClick = onOrders, modifier = Modifier.fillMaxWidth()) { Text("Ver meus pedidos") }
        OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth()) { Text("Voltar ao início") }
    }
}

@Composable
private fun QrDemonstrativo(seed: String) {
    Canvas(Modifier.size(168.dp).background(Color.White).padding(8.dp)) {
        val cells = 25
        val cell = size.width / cells
        val rnd = seed.hashCode()
        for (y in 0 until cells) for (x in 0 until cells) {
            val finder = (x < 7 && y < 7) || (x >= cells - 7 && y < 7) || (x < 7 && y >= cells - 7)
            val inFinder = if (x < 7 && y < 7) x in 0..6 && y in 0..6 else if (x >= cells - 7 && y < 7) x >= cells - 7 && y <= 6 else if (x < 7 && y >= cells - 7) x <= 6 && y >= cells - 7 else false
            val dark = if (finder && inFinder) {
                val lx = if (x >= cells - 7) x - (cells - 7) else x
                val ly = if (y >= cells - 7) y - (cells - 7) else y
                lx == 0 || lx == 6 || ly == 0 || ly == 6 || (lx in 2..4 && ly in 2..4)
            } else ((x * 31 + y * 17 + rnd) ushr ((x + y) % 13)) % 3 != 0
            if (dark) drawRect(Color.Black, androidx.compose.ui.geometry.Offset(x * cell, y * cell), androidx.compose.ui.geometry.Size(cell * .88f, cell * .88f))
        }
    }
}

@Composable
private fun TelaPedidos(pedidos: List<Pedido>, carregando: Boolean, erro: String, onRetry: () -> Unit, onBack: () -> Unit, onOpen: (Pedido) -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Pedidos", color = Vinho, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Acompanhe os pedidos registrados no sistema.", color = Grafite, fontSize = 13.sp)
            }
            TextButton(onClick = onRetry, enabled = !carregando) {
                Text("Atualizar", color = Vinho)
            }
        }
        if (carregando) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Vinho)
            }
        } else if (erro.isNotBlank()) {
            Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(erro, color = Vermelho, textAlign = TextAlign.Center)
                Button(onClick = onRetry) { Text("Tentar novamente") }
            }
        } else if (pedidos.isEmpty()) {
            EmptyState("Nenhum pedido registrado", "Quando você fizer um pedido, ele aparecerá aqui.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(pedidos, key = { it.codigo }) { p ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(p.codigo, color = Vinho, fontWeight = FontWeight.Bold)
                            Text("${p.kit} • ${p.quantidade} unidade(s)", color = Grafite)
                            Text("Status: ${p.status}", color = if (p.status == "Retirado" || p.status == "Retirada confirmada") Verde else Vermelho, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            TextButton(onClick = { onOpen(p) }) { Text("Ver detalhes") }
                        }
                    }
                }
            }
        }
        TextButton(onClick = onBack) { Text("Voltar") }
    }
}

@Composable
private fun TelaAtendentePagamentos(
    pagamentos: List<PagamentoApi>,
    carregando: Boolean,
    erro: String,
    mensagem: String,
    emProcessamento: String?,
    onAtualizar: () -> Unit,
    onAtualizarStatus: (PagamentoApi, String) -> Unit,
    onVoltar: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().background(Creme).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Gestão de pagamentos", color = Vinho, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Confira os pagamentos e registre a confirmação.", color = Grafite, fontSize = 13.sp)
            }
            TextButton(onClick = onAtualizar) { Text("Atualizar", color = Vinho) }
        }
        if (mensagem.isNotBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = Verde.copy(alpha = 0.12f))) {
                Text(mensagem, Modifier.padding(12.dp), color = Verde, fontWeight = FontWeight.Medium)
            }
        }
        if (erro.isNotBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = Vermelho.copy(alpha = 0.10f))) {
                Text(erro, Modifier.padding(12.dp), color = Vermelho)
            }
        }
        if (carregando) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Vinho)
            }
        } else if (pagamentos.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Nenhum pagamento registrado", color = Vinho, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Quando um comprador realizar um pedido, o pagamento aparecerá aqui.", color = Grafite, textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(pagamentos, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Pedido ${item.pedidoCodigo ?: item.pedidoId.take(8)}", color = Vinho, fontWeight = FontWeight.Bold)
                                Surface(color = when (item.status.uppercase()) {
                                    "APROVADO" -> Verde.copy(alpha = 0.14f)
                                    "RECUSADO", "CANCELADO" -> Vermelho.copy(alpha = 0.12f)
                                    else -> Creme
                                }, shape = RoundedCornerShape(50)) {
                                    Text(item.status.replaceFirstChar { it.uppercase() }, Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = Grafite, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Text(item.nomeComprador ?: "Comprador", color = Grafite, fontWeight = FontWeight.SemiBold)
                            Text("Forma de pagamento: ${item.metodo}", color = Grafite, fontSize = 13.sp)
                            Text("Valor: ${moeda(item.valor)}", color = Vinho, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            if (item.status.equals("PENDENTE", ignoreCase = true)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onAtualizarStatus(item, "APROVADO") },
                                        enabled = emProcessamento == null,
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = Vinho),
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text(if (emProcessamento == item.id) "Aguarde..." else "Confirmar pagamento") }
                                    OutlinedButton(
                                        onClick = { onAtualizarStatus(item, "RECUSADO") },
                                        enabled = emProcessamento == null,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("Recusar", color = Vinho) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelaResponsavelRetirada(
    retiradas: List<RetiradaResponse>,
    carregando: Boolean,
    erro: String,
    mensagem: String,
    emProcessamento: String?,
    onAtualizar: () -> Unit,
    onConfirmar: (RetiradaResponse) -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TituloSecao("Retiradas pendentes", "Confira os dados do comprador e confirme a entrega do pedido.")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            OutlinedButton(onClick = onAtualizar, enabled = !carregando && emProcessamento == null) {
                Text("Atualizar lista")
            }
        }
        if (mensagem.isNotBlank()) {
            Text(mensagem, color = Verde, fontWeight = FontWeight.SemiBold)
        }
        if (erro.isNotBlank()) {
            Text(erro, color = Vermelho)
            Button(onClick = onAtualizar, enabled = !carregando) { Text("Tentar novamente") }
        }
        when {
            carregando -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Vinho)
            }
            retiradas.isEmpty() && erro.isBlank() -> EmptyState(
                "Nenhuma retirada pendente",
                "Quando houver pedidos pagos ou prontos para retirada, eles aparecerão aqui."
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(retiradas, key = { it.id }) { retirada ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                "Pedido ${retirada.codigo_pedido ?: retirada.pedido_id}",
                                color = Vinho,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                            Text("Código de retirada: ${retirada.codigo_retirada ?: "Não informado"}", color = Grafite)
                            Text("Comprador: ${retirada.nome_comprador ?: "Não informado"}", color = Grafite)
                            Text("Telefone: ${retirada.telefone_comprador ?: "Não informado"}", color = Grafite)
                            Text("Valor: ${retirada.valor_total?.let { moeda(it) } ?: "Não informado"}", color = Grafite)
                            Text("Situação: ${retirada.status}", color = Vermelho, fontWeight = FontWeight.SemiBold)
                            Button(
                                onClick = { onConfirmar(retirada) },
                                enabled = emProcessamento == null,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Verde)
                            ) {
                                if (emProcessamento == retirada.id) {
                                    CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("Confirmar retirada")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelaPedido(pedido: Pedido, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TituloSecao("Detalhes do pedido", pedido.codigo)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResumoPedido(pedido)
                HorizontalDivider(color = Creme)
                Text("Status: ${pedido.status}", color = Vinho, fontWeight = FontWeight.Bold)
                Text("Código para identificação: ${pedido.codigo}", color = Grafite)

            }
        }
        TextButton(onClick = onBack) { Text("Voltar aos pedidos") }
    }
}

@Composable
private fun TelaAdmin(
    kits: List<Kit>,
    pedidos: List<Pedido>,
    codigoBusca: String,
    onCodigo: (String) -> Unit,
    mensagem: String,
    onStockChanged: () -> Unit,
    onValidate: () -> Unit,
    onStatus: (Pedido, String) -> Unit,
    onBack: () -> Unit,
    onUsers: () -> Unit,
    onEvents: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TituloSecao("Painel de gestão", "Acompanhe pedidos, estoque e operações do evento.")
        Button(
            onClick = onUsers,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Vinho)
        ) {
            Text("Gerenciar usuários")
        }
        Button(
            onClick = onEvents,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Vinho)
        ) {
            Text("Gerenciar eventos")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniIndicador("Pedidos", pedidos.size.toString(), Modifier.weight(1f))
            MiniIndicador("Kits", kits.size.toString(), Modifier.weight(1f))
            MiniIndicador("Retirados", pedidos.count { it.status == "Retirado" }.toString(), Modifier.weight(1f))
        }
        Text("Estoque de kits", color = Grafite, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        kits.forEach { kit ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(kit.nome, color = Vinho, fontWeight = FontWeight.Bold)
                        Text("Estoque: ${kit.estoque}", color = Grafite, fontSize = 12.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            if (kit.preco > 0) moeda(kit.preco) else "A definir",
                            color = Vinho,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        Text("Para atualizar o estoque, acesse Gestão de eventos → Gerenciar lotes e produtos.", color = Grafite, fontSize = 11.sp, lineHeight = 16.sp)

        Text("Registrar retirada", color = Grafite, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        OutlinedTextField(value = codigoBusca, onValueChange = onCodigo, modifier = Modifier.fillMaxWidth(), label = { Text("Código do pedido") }, singleLine = true)
        Button(onClick = onValidate, modifier = Modifier.fillMaxWidth()) { Text("Marcar pedido como retirado") }
        if (mensagem.isNotBlank()) Text(mensagem, color = if (mensagem.startsWith("Retirada") || mensagem.startsWith("Status") || mensagem.startsWith("Pedidos sincronizados")) Verde else Vermelho, fontWeight = FontWeight.SemiBold)
        Text("Pedidos recentes", color = Grafite, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        if (pedidos.isEmpty()) Text("Ainda não há pedidos.", color = Grafite)
        pedidos.forEach { p ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("${p.codigo} • ${p.cliente}", color = Vinho, fontWeight = FontWeight.Bold)
                    Text("${p.kit} • ${p.quantidade} • ${p.status}", color = Grafite, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        TextButton(onClick = { onStatus(p, "AGUARDANDO_PAGAMENTO") }) { Text("Pendente") }
                        TextButton(onClick = { onStatus(p, "PAGO") }) { Text("Pago") }
                        TextButton(onClick = { onStatus(p, "RETIRADO") }) { Text("Retirado") }
                    }
                }
            }
        }

        TextButton(onClick = onBack) { Text("Voltar ao início") }
    }
}

@Composable
private fun MiniIndicador(rotulo: String, valor: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Vinho), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(valor, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(rotulo, color = Creme, fontSize = 11.sp)
        }
    }
}

@Composable
private fun TituloSecao(titulo: String, subtitulo: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(titulo, color = Vinho, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text(subtitulo, color = Grafite, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun EmptyState(titulo: String, descricao: String) {
    Column(Modifier.fillMaxWidth().padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titulo, color = Vinho, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(descricao, color = Grafite, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ResumoPedido(p: Pedido) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("Comprador: ${p.cliente}", color = Grafite)
        Text("Telefone: ${p.telefone}", color = Grafite)
        Text("Kit: ${p.kit}", color = Grafite)
        Text("Quantidade: ${p.quantidade}", color = Grafite)
        Text("Pagamento: ${p.pagamento}", color = Grafite)
        Text("Total: ${if (p.total > 0) moeda(p.total) else "A definir"}", color = Vinho, fontWeight = FontWeight.Bold)
    }
}

private fun moeda(valor: Double): String = "R$ " + String.format(java.util.Locale("pt", "BR"), "%.2f", valor)
