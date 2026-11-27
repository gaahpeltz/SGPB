
const pool = require('../config/database');

// Lista os pagamentos do comprador autenticado
async function listarMeus(req, res) {
    try {
        const resultado = await pool.query(
            `SELECT
                pg.id,
                pg.pedido_id,
                p.codigo AS pedido_codigo,
                pg.metodo,
                pg.status,
                pg.valor,
                pg.referencia_transacao,
                pg.pago_em,
                pg.criado_em
             FROM pagamento pg
             INNER JOIN pedido p ON p.id = pg.pedido_id
             WHERE p.usuario_id = $1::uuid
             ORDER BY pg.criado_em DESC`,
            [req.usuario.id]
        );

        return res.status(200).json({
            total: resultado.rows.length,
            pagamentos: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar pagamentos:', erro);

        return res.status(500).json({
            mensagem: 'Erro ao consultar os pagamentos.'
        });
    }
}

// Registra uma solicitação de pagamento
async function cadastrar(req, res) {
    let conexao;
    let transacaoIniciada = false;

    try {
        conexao = await pool.connect();

        const {
            pedido_id,
            metodo,
            referencia_transacao
        } = req.body;

        const metodosPermitidos = [
            'PIX',
            'DINHEIRO',
            'CARTAO',
            'OUTRO'
        ];

        if (!pedido_id || !metodo) {
            return res.status(400).json({
                mensagem: 'Pedido e método de pagamento são obrigatórios.'
            });
        }

        if (!metodosPermitidos.includes(metodo)) {
            return res.status(400).json({
                mensagem: 'Método de pagamento inválido.'
            });
        }

        await conexao.query('BEGIN');
        transacaoIniciada = true;

        // Busca e bloqueia o pedido do comprador
        const pedido = await conexao.query(
            `SELECT id, valor_total, status
             FROM pedido
             WHERE id = $1::uuid
               AND usuario_id = $2::uuid
             FOR UPDATE`,
            [pedido_id, req.usuario.id]
        );

        if (pedido.rows.length === 0) {
            await conexao.query('ROLLBACK');
            transacaoIniciada = false;

            return res.status(404).json({
                mensagem: 'Pedido não encontrado.'
            });
        }

        const dadosPedido = pedido.rows[0];

        if (dadosPedido.status !== 'AGUARDANDO_PAGAMENTO') {
            await conexao.query('ROLLBACK');
            transacaoIniciada = false;

            return res.status(400).json({
                mensagem: 'Este pedido não está aguardando pagamento.'
            });
        }

        if (Number(dadosPedido.valor_total) <= 0) {
            await conexao.query('ROLLBACK');
            transacaoIniciada = false;

            return res.status(400).json({
                mensagem: 'O valor do pedido deve ser maior que zero.'
            });
        }

        // Impede pagamentos duplicados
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
            transacaoIniciada = false;

            return res.status(409).json({
                mensagem: 'Este pedido já possui um pagamento pendente ou aprovado.'
            });
        }

        // Registra o pagamento
        const resultado = await conexao.query(
            `INSERT INTO pagamento
                (pedido_id, metodo, status, valor, referencia_transacao)
             VALUES ($1::uuid, $2::varchar, 'PENDENTE', $3::numeric, $4::varchar)
             RETURNING *`,
            [
                pedido_id,
                metodo,
                dadosPedido.valor_total,
                referencia_transacao || null
            ]
        );

        await conexao.query('COMMIT');
        transacaoIniciada = false;

        return res.status(201).json({
            mensagem: 'Pagamento registrado e aguardando confirmação.',
            pagamento: resultado.rows[0]
        });

    } catch (erro) {
        if (conexao && transacaoIniciada) {
            try {
                await conexao.query('ROLLBACK');
            } catch (erroRollback) {
                console.error('Erro no rollback do pagamento:', erroRollback);
            }
        }

        console.error('Erro ao registrar pagamento:', erro);

        return res.status(500).json({
            mensagem: 'Erro interno ao registrar pagamento.',
            detalhe: erro.message,
            codigo: erro.code || null
        });

    } finally {
        if (conexao) {
            conexao.release();
        }
    }
}

// Lista todos os pagamentos (administrador)
async function listarTodos(req, res) {
    try {
        const resultado = await pool.query(
            `SELECT
                pg.id,
                pg.pedido_id,
                p.codigo AS pedido_codigo,
                p.nome_comprador,
                pg.metodo,
                pg.status,
                pg.valor,
                pg.referencia_transacao,
                pg.pago_em,
                pg.criado_em
             FROM pagamento pg
             INNER JOIN pedido p ON p.id = pg.pedido_id
             ORDER BY pg.criado_em DESC`
        );

        return res.status(200).json({
            total: resultado.rows.length,
            pagamentos: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar pagamentos:', erro);

        return res.status(500).json({
            mensagem: 'Erro ao consultar os pagamentos.'
        });
    }
}

// Atualiza o status do pagamento (administrador)
async function atualizarStatus(req, res) {
    let conexao;
    let transacaoIniciada = false;

    try {
        conexao = await pool.connect();

        const { id } = req.params;
        const { status, referencia_transacao } = req.body;

        const statusPermitidos = [
            'APROVADO',
            'RECUSADO',
            'CANCELADO'
        ];

        if (!statusPermitidos.includes(status)) {
            return res.status(400).json({
                mensagem: 'Status de pagamento inválido.'
            });
        }

        await conexao.query('BEGIN');
        transacaoIniciada = true;

        // Busca e bloqueia o pagamento e o pedido
        const consulta = await conexao.query(
            `SELECT
                pg.id,
                pg.pedido_id,
                pg.status AS pagamento_status,
                p.status AS pedido_status
             FROM pagamento pg
             INNER JOIN pedido p ON p.id = pg.pedido_id
             WHERE pg.id = $1::uuid
             FOR UPDATE OF pg, p`,
            [id]
        );

        if (consulta.rows.length === 0) {
            await conexao.query('ROLLBACK');
            transacaoIniciada = false;

            return res.status(404).json({
                mensagem: 'Pagamento não encontrado.'
            });
        }

        const pagamento = consulta.rows[0];

        if (pagamento.pagamento_status !== 'PENDENTE') {
            await conexao.query('ROLLBACK');
            transacaoIniciada = false;

            return res.status(400).json({
                mensagem: 'Somente pagamentos pendentes podem ser atualizados.'
            });
        }

        if (
            status === 'APROVADO' &&
            pagamento.pedido_status !== 'AGUARDANDO_PAGAMENTO'
        ) {
            await conexao.query('ROLLBACK');
            transacaoIniciada = false;

            return res.status(400).json({
                mensagem: 'O pedido não está aguardando pagamento.'
            });
        }

        // Atualiza o pagamento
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

        // Se aprovado, atualiza também o pedido
        if (status === 'APROVADO') {
            await conexao.query(
                `UPDATE pedido
                 SET status = 'PAGO',
                     atualizado_em = CURRENT_TIMESTAMP
                 WHERE id = $1::uuid`,
                [pagamento.pedido_id]
            );

            // Registra a alteração no histórico
            await conexao.query(
                `INSERT INTO pedido_status_historico
                    (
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
                    $5::text
                 )`,
                [
                    pagamento.pedido_id,
                    req.usuario.id,
                    'AGUARDANDO_PAGAMENTO',
                    'PAGO',
                    'Pagamento aprovado pelo administrador.'
                ]
            );
        }

        await conexao.query('COMMIT');
        transacaoIniciada = false;

        return res.status(200).json({
            mensagem: 'Status do pagamento atualizado com sucesso.',
            pagamento: resultado.rows[0]
        });

    } catch (erro) {
        if (conexao && transacaoIniciada) {
            try {
                await conexao.query('ROLLBACK');
            } catch (erroRollback) {
                console.error('Erro ao desfazer transação:', erroRollback);
            }
        }

        console.error(
            'ERRO COMPLETO AO ATUALIZAR PAGAMENTO:',
            erro
        );

        return res.status(500).json({
            mensagem: 'Erro interno ao atualizar pagamento.',
            detalhe: erro.message,
            codigo: erro.code || null
        });

    } finally {
        if (conexao) {
            conexao.release();
        }
    }
}

module.exports = {
    listarMeus,
    cadastrar,
    listarTodos,
    atualizarStatus
};
