
const pool = require('../config/database');

// Lista os pedidos do comprador autenticado
async function listar(req, res) {
    try {
        const resultado = await pool.query(
            `SELECT
                p.id,
                p.evento_id,
                p.codigo,
                p.status,
                p.valor_total,
                p.nome_comprador,
                p.telefone_comprador,
                p.criado_em,
                pr.nome AS produto,
                pi.quantidade,
                pi.preco_unitario,
                pi.subtotal
             FROM pedido p
             LEFT JOIN pedido_item pi ON pi.pedido_id = p.id
             LEFT JOIN lote_produto lp ON lp.id = pi.lote_produto_id
             LEFT JOIN produto pr ON pr.id = lp.produto_id
             WHERE p.usuario_id = $1
             ORDER BY p.criado_em DESC`,
            [req.usuario.id]
        );

        return res.status(200).json({
            total: resultado.rows.length,
            pedidos: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar pedidos:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro ao consultar os pedidos.'
        });
    }
}

// Lista todos os pedidos para o administrador
async function listarTodos(req, res) {
    try {
        const resultado = await pool.query(
            `SELECT
                p.id,
                p.evento_id,
                p.codigo,
                p.status,
                p.valor_total,
                p.nome_comprador,
                p.telefone_comprador,
                p.criado_em,
                pr.nome AS produto,
                pi.quantidade,
                pi.preco_unitario,
                pi.subtotal
             FROM pedido p
             LEFT JOIN pedido_item pi ON pi.pedido_id = p.id
             LEFT JOIN lote_produto lp ON lp.id = pi.lote_produto_id
             LEFT JOIN produto pr ON pr.id = lp.produto_id
             ORDER BY p.criado_em DESC`
        );

        return res.status(200).json({
            total: resultado.rows.length,
            pedidos: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar todos os pedidos:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro ao consultar os pedidos.'
        });
    }
}

// Cria um novo pedido
async function cadastrar(req, res) {
    const conexao = await pool.connect();

    try {
        const { lote_produto_id, quantidade } = req.body;

        if (!lote_produto_id || !Number.isInteger(quantidade) || quantidade <= 0) {
            return res.status(400).json({
                mensagem: 'Informe o produto do lote e uma quantidade inteira maior que zero.'
            });
        }

        await conexao.query('BEGIN');

        // Busca os dados do comprador
        const comprador = await conexao.query(
            `SELECT nome, telefone
             FROM usuario
             WHERE id = $1 AND ativo = TRUE`,
            [req.usuario.id]
        );

        if (comprador.rows.length === 0) {
            await conexao.query('ROLLBACK');

            return res.status(404).json({
                mensagem: 'Comprador não encontrado ou inativo.'
            });
        }

        // Telefone opcional
        const { nome, telefone } = comprador.rows[0];

        // Verifica e bloqueia o produto
        const produto = await conexao.query(
            `SELECT
                lp.id,
                lp.preco,
                lp.quantidade_disponivel,
                l.evento_id,
                l.ativo AS lote_ativo,
                l.data_inicio,
                l.data_fim,
                p.nome AS produto
             FROM lote_produto lp
             INNER JOIN lote l ON l.id = lp.lote_id
             INNER JOIN produto p ON p.id = lp.produto_id
             INNER JOIN evento e ON e.id = l.evento_id
             WHERE lp.id = $1
               AND p.ativo = TRUE
               AND e.status = 'ABERTO'
             FOR UPDATE OF lp`,
            [lote_produto_id]
        );

        if (produto.rows.length === 0) {
            await conexao.query('ROLLBACK');

            return res.status(404).json({
                mensagem: 'Produto não encontrado ou indisponível para venda.'
            });
        }

        const item = produto.rows[0];
        const agora = new Date();

        if (
            !item.lote_ativo ||
            agora < new Date(item.data_inicio) ||
            agora > new Date(item.data_fim)
        ) {
            await conexao.query('ROLLBACK');

            return res.status(400).json({
                mensagem: 'Este lote não está disponível para venda.'
            });
        }

        if (item.quantidade_disponivel < quantidade) {
            await conexao.query('ROLLBACK');

            return res.status(400).json({
                mensagem: `Estoque insuficiente. Disponível: ${item.quantidade_disponivel}.`
            });
        }

        const preco = Number(item.preco);
        const subtotal = Number((preco * quantidade).toFixed(2));

        const codigo = `SGPB-${Date.now()}-${Math.floor(Math.random() * 1000)}`;

        // Cria o pedido
        const pedido = await conexao.query(
            `INSERT INTO pedido
                (usuario_id, evento_id, codigo, status, valor_total,
                 nome_comprador, telefone_comprador)
             VALUES ($1, $2, $3, 'AGUARDANDO_PAGAMENTO', $4, $5, $6)
             RETURNING *`,
            [
                req.usuario.id,
                item.evento_id,
                codigo,
                subtotal,
                nome,
                telefone
            ]
        );

        const pedidoCriado = pedido.rows[0];

        // Registra o item comprado
        await conexao.query(
            `INSERT INTO pedido_item
                (pedido_id, lote_produto_id, quantidade, preco_unitario, subtotal)
             VALUES ($1, $2, $3, $4, $5)`,
            [
                pedidoCriado.id,
                item.id,
                quantidade,
                preco,
                subtotal
            ]
        );

        // Atualiza o estoque
        await conexao.query(
            `UPDATE lote_produto
             SET quantidade_disponivel = quantidade_disponivel - $1
             WHERE id = $2`,
            [quantidade, item.id]
        );

        // Registra o histórico inicial
        await conexao.query(
            `INSERT INTO pedido_status_historico
                (pedido_id, usuario_id, status_anterior, status_novo, observacao)
             VALUES ($1, $2, NULL, 'AGUARDANDO_PAGAMENTO', $3)`,
            [
                pedidoCriado.id,
                req.usuario.id,
                'Pedido criado.'
            ]
        );

        await conexao.query('COMMIT');

        return res.status(201).json({
            mensagem: 'Pedido criado com sucesso.',
            pedido: pedidoCriado,
            produto: item.produto,
            quantidade,
            preco_unitario: preco,
            subtotal
        });

    } catch (erro) {
        await conexao.query('ROLLBACK');

        console.error('Erro ao criar pedido:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro interno ao criar pedido.'
        });

    } finally {
        conexao.release();
    }
}

// Atualiza o status de um pedido
async function atualizarStatus(req, res) {
    const conexao = await pool.connect();

    try {
        const { id } = req.params;
        const { status, observacao } = req.body;

        const statusPermitidos = [
            'AGUARDANDO_PAGAMENTO',
            'PAGO',
            'EM_PREPARACAO',
            'PRONTO',
            'RETIRADO',
            'CANCELADO'
        ];

        if (!statusPermitidos.includes(status)) {
            return res.status(400).json({
                mensagem: 'Status do pedido inválido.'
            });
        }

        await conexao.query('BEGIN');

        // Localiza o pedido e bloqueia durante a atualização
        const pedido = await conexao.query(
            `SELECT id, status
             FROM pedido
             WHERE id = $1
             FOR UPDATE`,
            [id]
        );

        if (pedido.rows.length === 0) {
            await conexao.query('ROLLBACK');

            return res.status(404).json({
                mensagem: 'Pedido não encontrado.'
            });
        }

        const statusAnterior = pedido.rows[0].status;

        // Atualiza o pedido
        const atualizado = await conexao.query(
            `UPDATE pedido
             SET status = $1
             WHERE id = $2
             RETURNING *`,
            [status, id]
        );

        // Ao marcar o pedido como pago pelo painel administrativo,
        // sincroniza também o registro de pagamento pendente, quando existir.
        if (status === 'PAGO') {
            await conexao.query(
                `UPDATE pagamento
                 SET status = 'APROVADO',
                     pago_em = CURRENT_TIMESTAMP,
                     atualizado_em = CURRENT_TIMESTAMP
                 WHERE pedido_id = $1
                   AND status = 'PENDENTE'`,
                [id]
            );
        }

        // Registra a alteração no histórico
        await conexao.query(
            `INSERT INTO pedido_status_historico
                (pedido_id, usuario_id, status_anterior, status_novo, observacao)
             VALUES ($1, $2, $3, $4, $5)`,
            [
                id,
                req.usuario.id,
                statusAnterior,
                status,
                observacao || 'Status atualizado pelo administrador.'
            ]
        );

        await conexao.query('COMMIT');

        return res.status(200).json({
            mensagem: 'Status do pedido atualizado com sucesso.',
            pedido: atualizado.rows[0]
        });

    } catch (erro) {
        await conexao.query('ROLLBACK');

        console.error('Erro ao atualizar pedido:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro interno ao atualizar o pedido.'
        });

    } finally {
        conexao.release();
    }
}

module.exports = {
    listar,
    listarTodos,
    cadastrar,
    atualizarStatus
};
