
const pool = require('../config/database');

// ==========================================
// LISTAR PAGAMENTOS DO COMPRADOR
// ==========================================
const listarMeus = async (req, res) => {
    try {
        const usuarioId = req.usuario.id;

        const resultado = await pool.query(
            `SELECT pg.*
             FROM pagamento pg
             INNER JOIN pedido pe ON pe.id = pg.pedido_id
             WHERE pe.usuario_id = $1::uuid
             ORDER BY pg.criado_em DESC`,
            [usuarioId]
        );

        return res.status(200).json({
            total: resultado.rows.length,
            pagamentos: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar meus pagamentos:', erro);

        return res.status(500).json({
            mensagem: 'Erro interno ao listar pagamentos.'
        });
    }
};


// ==========================================
// CADASTRAR PAGAMENTO SIMULADO
// ==========================================
const cadastrar = async (req, res) => {
    const conexao = await pool.connect();

    try {
        const usuarioId = req.usuario.id;
        const { pedido_id, metodo, referencia_transacao } = req.body;

        const metodosPermitidos = [
            'PIX',
            'DINHEIRO',
            'CARTAO',
            'OUTRO'
        ];

        if (!pedido_id || !metodo) {
            return res.status(400).json({
                mensagem: 'Informe o pedido e o método de pagamento.'
            });
        }

        if (!metodosPermitidos.includes(metodo)) {
            return res.status(400).json({
                mensagem: 'Método de pagamento inválido.'
            });
        }

        await conexao.query('BEGIN');

        // Busca o pedido pertencente ao comprador autenticado.
        const pedido = await conexao.query(
            `SELECT id, usuario_id, valor_total, status
             FROM pedido
             WHERE id = $1::uuid
               AND usuario_id = $2::uuid
             FOR UPDATE`,
            [pedido_id, usuarioId]
        );

        if (pedido.rows.length === 0) {
            await conexao.query('ROLLBACK');

            return res.status(404).json({
                mensagem: 'Pedido não encontrado para este comprador.'
            });
        }

        const dadosPedido = pedido.rows[0];

        // Valida o valor do pedido.
        if (Number(dadosPedido.valor_total) <= 0) {
            await conexao.query('ROLLBACK');

            return res.status(400).json({
                mensagem: 'O valor do pedido é inválido.'
            });
        }

        // Verifica se o pedido está aguardando pagamento.
        if (dadosPedido.status !== 'AGUARDANDO_PAGAMENTO') {
            await conexao.query('ROLLBACK');

            return res.status(400).json({
                mensagem: 'Este pedido não está aguardando pagamento.'
            });
        }

        // Impede pagamentos duplicados pendentes ou aprovados.
        const pagamentoExistente = await conexao.query(
            `SELECT id
             FROM pagamento
             WHERE pedido_id = $1::uuid
               AND status IN ('PENDENTE', 'APROVADO')
             LIMIT 1`,
            [pedido_id]
        );

        if (pagamentoExistente.rows.length > 0) {
            await conexao.query('ROLLBACK');

            return res.status(409).json({
                mensagem: 'Este pedido já possui um pagamento pendente ou aprovado.'
            });
        }

        // Registra o pagamento como pendente.
        // Não existe cobrança bancária real.
        const resultado = await conexao.query(
            `INSERT INTO pagamento (
                pedido_id,
                metodo,
                status,
                valor,
                referencia_transacao
             )
             VALUES (
                $1::uuid,
                $2::varchar,
                'PENDENTE',
                $3::numeric,
                $4::varchar
             )
             RETURNING *`,
            [
                pedido_id,
                metodo,
                dadosPedido.valor_total,
                referencia_transacao || null
            ]
        );

        await conexao.query('COMMIT');

        return res.status(201).json({
            mensagem: 'Pagamento simulado cadastrado com sucesso. Aguardando aprovação do administrador.',
            pagamento: resultado.rows[0]
        });

    } catch (erro) {
        await conexao.query('ROLLBACK');

        console.error('Erro ao cadastrar pagamento:', erro);

        return res.status(500).json({
            mensagem: 'Erro interno ao cadastrar pagamento.'
        });

    } finally {
        conexao.release();
    }
};


// ==========================================
// LISTAR TODOS OS PAGAMENTOS (ADMINISTRADOR)
// ==========================================
const listarTodos = async (req, res) => {
    try {
        const resultado = await pool.query(
            `SELECT
                pg.*,
                pe.codigo AS pedido_codigo,
                pe.usuario_id AS comprador_id,
                pe.nome_comprador,
                pe.telefone_comprador,
                pe.valor_total AS pedido_valor_total
             FROM pagamento pg
             INNER JOIN pedido pe ON pe.id = pg.pedido_id
             ORDER BY pg.criado_em DESC`
        );

        return res.status(200).json({
            total: resultado.rows.length,
            pagamentos: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar todos os pagamentos:', erro);

        return res.status(500).json({
            mensagem: 'Erro interno ao listar pagamentos.'
        });
    }
};


// ==========================================
// ATUALIZAR STATUS DO PAGAMENTO
// ADMINISTRADOR E ATENDENTE
// ==========================================
const atualizarStatus = async (req, res) => {
    const conexao = await pool.connect();

    try {
        const { id } = req.params;
        const { status, referencia_transacao } = req.body;
        const usuarioId = req.usuario.id;

        const statusPermitidos = [
            'APROVADO',
            'RECUSADO',
            'CANCELADO'
        ];

        if (!status || !statusPermitidos.includes(status)) {
            return res.status(400).json({
                mensagem: 'Status inválido. Utilize APROVADO, RECUSADO ou CANCELADO.'
            });
        }

        await conexao.query('BEGIN');

        // Localiza e bloqueia o pagamento e o pedido.
        const pagamento = await conexao.query(
            `SELECT
                pg.id,
                pg.pedido_id,
                pg.status AS pagamento_status,
                pe.status AS pedido_status
             FROM pagamento pg
             INNER JOIN pedido pe ON pe.id = pg.pedido_id
             WHERE pg.id = $1::uuid
             FOR UPDATE OF pg, pe`,
            [id]
        );

        if (pagamento.rows.length === 0) {
            await conexao.query('ROLLBACK');

            return res.status(404).json({
                mensagem: 'Pagamento não encontrado.'
            });
        }

        const dados = pagamento.rows[0];

        if (dados.pagamento_status !== 'PENDENTE') {
            await conexao.query('ROLLBACK');

            return res.status(400).json({
                mensagem: 'Somente pagamentos pendentes podem ser atualizados.'
            });
        }

        // Atualiza o pagamento.
        const resultado = await conexao.query(
            `UPDATE pagamento
             SET status = $1::varchar,
                 referencia_transacao = COALESCE(
                     $2::varchar,
                     referencia_transacao
                 ),
                 pago_em = CASE
                     WHEN $4::boolean = TRUE
                     THEN CURRENT_TIMESTAMP
                     ELSE pago_em
                 END,
                 atualizado_em = CURRENT_TIMESTAMP
             WHERE id = $3::uuid
             RETURNING *`,
            [
                status,
                referencia_transacao || null,
                id,
                status === 'APROVADO'
            ]
        );

        // Se aprovado, atualiza o pedido para PAGO.
        if (status === 'APROVADO') {
            await conexao.query(
                `UPDATE pedido
                 SET status = $1::varchar,
                     atualizado_em = CURRENT_TIMESTAMP
                 WHERE id = $2::uuid`,
                [
                    'PAGO',
                    dados.pedido_id
                ]
            );

            // Registra a alteração no histórico.
            await conexao.query(
                `INSERT INTO pedido_status_historico (
                    pedido_id,
                    usuario_id,
                    status_anterior,
                    status_novo,
                    observacao
                 )
                 VALUES (
                    $1::uuid,
                    $2::uuid,
                    $3::varchar,
                    $4::varchar,
                    $5::varchar
                 )`,
                [
                    dados.pedido_id,
                    usuarioId,
                    dados.pedido_status,
                    'PAGO',
                    'Pedido marcado como pago após aprovação do pagamento simulado.'
                ]
            );
        }

        await conexao.query('COMMIT');

        return res.status(200).json({
            mensagem: 'Status do pagamento simulado atualizado com sucesso.',
            pagamento: resultado.rows[0]
        });

    } catch (erro) {
        await conexao.query('ROLLBACK');

        console.error('Erro ao atualizar pagamento:', erro);

        return res.status(500).json({
            mensagem: 'Erro interno ao atualizar pagamento.'
        });

    } finally {
        conexao.release();
    }
};


// ==========================================
// EXPORTAR FUNÇÕES
// ==========================================
module.exports = {
    listarMeus,
    cadastrar,
    listarTodos,
    atualizarStatus
};
