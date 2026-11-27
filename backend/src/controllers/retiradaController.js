
const pool = require('../config/database');
const crypto = require('crypto');

// ==========================================
// COMPRADOR: LISTAR SUAS RETIRADAS
// ==========================================
async function listarMinhas(req, res) {
    try {
        const usuarioId = req.usuario.id;

        const resultado = await pool.query(
            `SELECT
                r.id,
                r.pedido_id,
                r.codigo_retirada,
                r.status,
                r.data_agendada,
                r.data_retirada,
                r.observacao,
                r.criado_em,
                p.codigo AS codigo_pedido,
                p.valor_total,
                c.token_qr,
                c.validado
            FROM app.retirada r
            INNER JOIN app.pedido p ON p.id = r.pedido_id
            LEFT JOIN app.comprovante_retirada c
                ON c.retirada_id = r.id
            WHERE p.usuario_id = $1::uuid
            ORDER BY r.criado_em DESC`,
            [usuarioId]
        );

        return res.status(200).json({
            total: resultado.rowCount,
            retiradas: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar retiradas do comprador:', erro);

        return res.status(500).json({
            mensagem: 'Erro ao consultar suas retiradas.'
        });
    }
}


// ==========================================
// ADMINISTRADOR: LISTAR TODAS AS RETIRADAS
// ==========================================
async function listarTodas(req, res) {
    try {
        const resultado = await pool.query(
            `SELECT
                r.id,
                r.pedido_id,
                r.usuario_responsavel_id,
                r.codigo_retirada,
                r.status,
                r.data_agendada,
                r.data_retirada,
                r.observacao,
                r.criado_em,
                p.codigo AS codigo_pedido,
                p.valor_total,
                p.nome_comprador,
                p.telefone_comprador,
                c.token_qr,
                c.validado
            FROM app.retirada r
            INNER JOIN app.pedido p ON p.id = r.pedido_id
            LEFT JOIN app.comprovante_retirada c
                ON c.retirada_id = r.id
            ORDER BY r.criado_em DESC`
        );

        return res.status(200).json({
            total: resultado.rowCount,
            retiradas: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar retiradas:', erro);

        return res.status(500).json({
            mensagem: 'Erro ao consultar retiradas.'
        });
    }
}


// ==========================================
// ADMINISTRADOR: CADASTRAR RETIRADA
// ==========================================
async function cadastrar(req, res) {
    const { pedido_id, observacao, data_agendada } = req.body;

    if (!pedido_id) {
        return res.status(400).json({
            mensagem: 'Informe o ID do pedido.'
        });
    }

    let conexao;

    try {
        conexao = await pool.connect();

        await conexao.query('BEGIN');

        // Bloqueia o pedido para impedir duas criações
        // simultâneas de retirada para o mesmo pedido.
        const pedido = await conexao.query(
            `SELECT id, status
             FROM app.pedido
             WHERE id = $1::uuid
             FOR UPDATE`,
            [pedido_id]
        );

        if (pedido.rowCount === 0) {
            await conexao.query('ROLLBACK');

            return res.status(404).json({
                mensagem: 'Pedido não encontrado.'
            });
        }

        if (!['PAGO', 'PRONTO'].includes(pedido.rows[0].status)) {
            await conexao.query('ROLLBACK');

            return res.status(400).json({
                mensagem: 'A retirada só pode ser criada para pedidos pagos ou prontos.'
            });
        }

        // Verifica se já existe retirada para o pedido.
        const existente = await conexao.query(
            `SELECT id
             FROM app.retirada
             WHERE pedido_id = $1::uuid
             LIMIT 1`,
            [pedido_id]
        );

        if (existente.rowCount > 0) {
            await conexao.query('ROLLBACK');

            return res.status(409).json({
                mensagem: 'Já existe uma retirada cadastrada para este pedido.',
                retirada_id: existente.rows[0].id
            });
        }

        const codigo =
            `RET-${Date.now()}-${crypto.randomBytes(4).toString('hex').toUpperCase()}`;

        const token = crypto.randomBytes(32).toString('hex');

        // Cria a retirada.
        const novaRetirada = await conexao.query(
            `INSERT INTO app.retirada (
                pedido_id,
                usuario_responsavel_id,
                codigo_retirada,
                status,
                data_agendada,
                observacao
            )
            VALUES ($1::uuid, NULL, $2, 'PENDENTE', $3, $4)
            RETURNING *`,
            [
                pedido_id,
                codigo,
                data_agendada || null,
                observacao || null
            ]
        );

        const retirada = novaRetirada.rows[0];

        // Cria o comprovante com token exclusivo.
        const comprovante = await conexao.query(
            `INSERT INTO app.comprovante_retirada (
                retirada_id,
                token_qr
            )
            VALUES ($1::uuid, $2)
            RETURNING *`,
            [retirada.id, token]
        );

        await conexao.query('COMMIT');

        return res.status(201).json({
            mensagem: 'Retirada cadastrada com sucesso.',
            retirada,
            comprovante: comprovante.rows[0]
        });

    } catch (erro) {
        if (conexao) {
            await conexao.query('ROLLBACK');
        }

        console.error('Erro ao cadastrar retirada:', erro);

        return res.status(500).json({
            mensagem: 'Erro ao cadastrar retirada.'
        });

    } finally {
        if (conexao) {
            conexao.release();
        }
    }
}


// ==========================================
// CONSULTAR UMA RETIRADA
// ==========================================
async function buscarPorId(req, res) {
    try {
        const { id } = req.params;
        const usuarioId = req.usuario.id;
        const perfil = req.usuario.perfil;

        let consulta = `
            SELECT
                r.*,
                p.codigo AS codigo_pedido,
                p.valor_total,
                p.nome_comprador,
                p.telefone_comprador,
                c.token_qr,
                c.validado,
                c.data_validacao
            FROM app.retirada r
            INNER JOIN app.pedido p ON p.id = r.pedido_id
            LEFT JOIN app.comprovante_retirada c
                ON c.retirada_id = r.id
            WHERE r.id = $1::uuid`;

        const parametros = [id];

        // O comprador só pode consultar suas próprias retiradas.
        if (perfil === 'COMPRADOR') {
            consulta += ' AND p.usuario_id = $2::uuid';
            parametros.push(usuarioId);
        }

        const resultado = await pool.query(
            consulta,
            parametros
        );

        if (resultado.rowCount === 0) {
            return res.status(404).json({
                mensagem: 'Retirada não encontrada.'
            });
        }

        return res.status(200).json(
            resultado.rows[0]
        );

    } catch (erro) {
        console.error('Erro ao consultar retirada:', erro);

        return res.status(500).json({
            mensagem: 'Erro ao consultar retirada.'
        });
    }
}


// ==========================================
// ADMINISTRADOR: VALIDAR CÓDIGO OU QR
// ==========================================
async function validarRetirada(req, res) {
    const { codigo } = req.body;

    if (!codigo || typeof codigo !== 'string' || !codigo.trim()) {
        return res.status(400).json({
            mensagem: 'Informe o código ou token da retirada.'
        });
    }

    let conexao;

    try {
        conexao = await pool.connect();

        await conexao.query('BEGIN');

        const identificador = codigo.trim();

        // Bloqueia os registros durante a validação.
        const resultado = await conexao.query(
            `SELECT
                r.id,
                r.pedido_id,
                r.status,
                r.codigo_retirada,
                p.status AS pedido_status,
                c.id AS comprovante_id,
                c.validado
            FROM app.retirada r
            INNER JOIN app.pedido p ON p.id = r.pedido_id
            INNER JOIN app.comprovante_retirada c
                ON c.retirada_id = r.id
            WHERE r.codigo_retirada = $1
               OR c.token_qr = $1
            ORDER BY r.id
            LIMIT 2
            FOR UPDATE OF r, p, c`,
            [identificador]
        );

        if (resultado.rowCount === 0) {
            await conexao.query('ROLLBACK');

            return res.status(404).json({
                mensagem: 'Código de retirada não encontrado.'
            });
        }

        // Evita validar caso o identificador corresponda
        // a mais de um registro.
        if (resultado.rowCount > 1) {
            await conexao.query('ROLLBACK');

            return res.status(409).json({
                mensagem: 'Identificador ambíguo. Verifique o código informado.'
            });
        }

        const dados = resultado.rows[0];

        if (dados.status !== 'PENDENTE' || dados.validado) {
            await conexao.query('ROLLBACK');

            return res.status(400).json({
                mensagem: 'Esta retirada já foi validada ou não está pendente.'
            });
        }

        if (!['PAGO', 'PRONTO'].includes(dados.pedido_status)) {
            await conexao.query('ROLLBACK');

            return res.status(400).json({
                mensagem: 'O pedido não está liberado para retirada.'
            });
        }

        const usuarioId = req.usuario.id;

        // Marca a retirada como realizada.
        await conexao.query(
            `UPDATE app.retirada
             SET status = 'REALIZADA',
                 usuario_responsavel_id = $2::uuid,
                 data_retirada = CURRENT_TIMESTAMP
             WHERE id = $1::uuid`,
            [dados.id, usuarioId]
        );

        // Marca o comprovante como validado.
        await conexao.query(
            `UPDATE app.comprovante_retirada
             SET validado = TRUE,
                 validado_por = $2::uuid,
                 data_validacao = CURRENT_TIMESTAMP
             WHERE id = $1::uuid`,
            [dados.comprovante_id, usuarioId]
        );

        // Atualiza o pedido.
        await conexao.query(
            `UPDATE app.pedido
             SET status = 'RETIRADO',
                 atualizado_em = CURRENT_TIMESTAMP
             WHERE id = $1::uuid`,
            [dados.pedido_id]
        );

        // Registra a mudança no histórico do pedido.
        await conexao.query(
            `INSERT INTO app.pedido_status_historico (
                pedido_id,
                usuario_id,
                status_anterior,
                status_novo,
                observacao
            )
            VALUES ($1::uuid, $2::uuid, $3, 'RETIRADO', $4)`,
            [
                dados.pedido_id,
                usuarioId,
                dados.pedido_status,
                'Retirada validada pelo administrador.'
            ]
        );

        await conexao.query('COMMIT');

        return res.status(200).json({
            mensagem: 'Retirada validada com sucesso.',
            status: 'REALIZADA',
            pedido_status: 'RETIRADO'
        });

    } catch (erro) {
        if (conexao) {
            await conexao.query('ROLLBACK');
        }

        console.error('Erro ao validar retirada:', erro);

        return res.status(500).json({
            mensagem: 'Erro ao validar retirada.'
        });

    } finally {
        if (conexao) {
            conexao.release();
        }
    }
}


// ==========================================
// ADMINISTRADOR: CANCELAR RETIRADA
// ==========================================
async function cancelarRetirada(req, res) {
    let conexao;

    try {
        conexao = await pool.connect();

        await conexao.query('BEGIN');

        const { id } = req.params;

        // Bloqueia a retirada para evitar cancelamento
        // simultâneo com a validação.
        const retirada = await conexao.query(
            `SELECT id, status
             FROM app.retirada
             WHERE id = $1::uuid
             FOR UPDATE`,
            [id]
        );

        if (retirada.rowCount === 0) {
            await conexao.query('ROLLBACK');

            return res.status(404).json({
                mensagem: 'Retirada não encontrada.'
            });
        }

        if (retirada.rows[0].status !== 'PENDENTE') {
            await conexao.query('ROLLBACK');

            return res.status(400).json({
                mensagem: 'Somente retiradas pendentes podem ser canceladas.'
            });
        }

        const resultado = await conexao.query(
            `UPDATE app.retirada
             SET status = 'CANCELADA'
             WHERE id = $1::uuid
             RETURNING *`,
            [id]
        );

        await conexao.query('COMMIT');

        return res.status(200).json({
            mensagem: 'Retirada cancelada com sucesso.',
            retirada: resultado.rows[0]
        });

    } catch (erro) {
        if (conexao) {
            await conexao.query('ROLLBACK');
        }

        console.error('Erro ao cancelar retirada:', erro);

        return res.status(500).json({
            mensagem: 'Erro ao cancelar retirada.'
        });

    } finally {
        if (conexao) {
            conexao.release();
        }
    }
}

// ==========================================
// RESPONSAVEL PELA RETIRADA: LISTAR PEDIDOS PENDENTES
// ==========================================
async function listarPendentesResponsavel(req, res) {
    try {
        const resultado = await pool.query(
            `SELECT
                p.id AS id,
                p.id AS pedido_id,
                r.codigo_retirada,
                p.codigo AS codigo_pedido,
                p.nome_comprador,
                p.telefone_comprador,
                p.valor_total,
                COALESCE(r.status, 'PENDENTE') AS status
            FROM app.pedido p
            LEFT JOIN app.retirada r
                ON r.pedido_id = p.id
            WHERE p.status IN ('PAGO', 'PRONTO')
              AND (r.id IS NULL OR r.status = 'PENDENTE')
            ORDER BY p.criado_em ASC`
        );

        return res.status(200).json({
            total: resultado.rowCount,
            retiradas: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar pedidos para retirada:', erro);

        return res.status(500).json({
            mensagem: 'Erro ao consultar pedidos pendentes de retirada.'
        });
    }
}


// ==========================================
// RESPONSAVEL PELA RETIRADA: CONFIRMAR
// ==========================================
async function confirmarRetiradaResponsavel(req, res) {
    const { id } = req.params;
    const usuarioId = req.usuario.id;

    let conexao;

    try {
        conexao = await pool.connect();

        await conexao.query('BEGIN');

        // Localiza e bloqueia o pedido.
        const resultadoPedido = await conexao.query(
            `SELECT id, status
             FROM app.pedido
             WHERE id = $1::uuid
             FOR UPDATE`,
            [id]
        );

        if (resultadoPedido.rowCount === 0) {
            await conexao.query('ROLLBACK');

            return res.status(404).json({
                mensagem: 'Pedido não encontrado.'
            });
        }

        const pedido = resultadoPedido.rows[0];

        if (!['PAGO', 'PRONTO'].includes(pedido.status)) {
            await conexao.query('ROLLBACK');

            return res.status(400).json({
                mensagem: 'Este pedido não está liberado para retirada.'
            });
        }

        // Verifica se já existe uma retirada.
        const resultadoRetirada = await conexao.query(
            `SELECT id, status
             FROM app.retirada
             WHERE pedido_id = $1::uuid
             FOR UPDATE`,
            [id]
        );

        let retiradaId;

        if (resultadoRetirada.rowCount > 0) {
            const retirada = resultadoRetirada.rows[0];

            if (retirada.status !== 'PENDENTE') {
                await conexao.query('ROLLBACK');

                return res.status(400).json({
                    mensagem: 'Esta retirada já foi realizada ou cancelada.'
                });
            }

            retiradaId = retirada.id;

            await conexao.query(
                `UPDATE app.retirada
                 SET status = 'REALIZADA',
                     usuario_responsavel_id = $2::uuid,
                     data_retirada = CURRENT_TIMESTAMP
                 WHERE id = $1::uuid`,
                [retiradaId, usuarioId]
            );

        } else {
            // Cria o registro de retirada caso ainda não exista.
            const codigo =
                `RET-${Date.now()}-${crypto.randomBytes(4).toString('hex').toUpperCase()}`;

            const novaRetirada = await conexao.query(
                `INSERT INTO app.retirada (
                    pedido_id,
                    usuario_responsavel_id,
                    codigo_retirada,
                    status,
                    data_retirada
                )
                VALUES ($1::uuid, $2::uuid, $3, 'REALIZADA', CURRENT_TIMESTAMP)
                RETURNING id`,
                [id, usuarioId, codigo]
            );

            retiradaId = novaRetirada.rows[0].id;
        }

        // Cria ou atualiza o comprovante.
        const comprovanteExistente = await conexao.query(
            `SELECT id
             FROM app.comprovante_retirada
             WHERE retirada_id = $1::uuid
             FOR UPDATE`,
            [retiradaId]
        );

        if (comprovanteExistente.rowCount > 0) {
            await conexao.query(
                `UPDATE app.comprovante_retirada
                 SET validado = TRUE,
                     validado_por = $2::uuid,
                     data_validacao = CURRENT_TIMESTAMP
                 WHERE retirada_id = $1::uuid`,
                [retiradaId, usuarioId]
            );
        } else {
            const token = crypto.randomBytes(32).toString('hex');

            await conexao.query(
                `INSERT INTO app.comprovante_retirada (
                    retirada_id,
                    token_qr,
                    validado,
                    validado_por,
                    data_validacao
                )
                VALUES ($1::uuid, $2, TRUE, $3::uuid, CURRENT_TIMESTAMP)`,
                [retiradaId, token, usuarioId]
            );
        }

        // Atualiza o pedido para RETIRADO.
        await conexao.query(
            `UPDATE app.pedido
             SET status = 'RETIRADO',
                 atualizado_em = CURRENT_TIMESTAMP
             WHERE id = $1::uuid`,
            [id]
        );

        // Registra a alteração no histórico.
        await conexao.query(
            `INSERT INTO app.pedido_status_historico (
                pedido_id,
                usuario_id,
                status_anterior,
                status_novo,
                observacao
            )
            VALUES ($1::uuid, $2::uuid, $3, 'RETIRADO', $4)`,
            [
                id,
                usuarioId,
                pedido.status,
                'Retirada confirmada pelo responsável pela retirada.'
            ]
        );

        await conexao.query('COMMIT');

        return res.status(200).json({
            mensagem: 'Retirada confirmada com sucesso.',
            status: 'REALIZADA',
            pedido_status: 'RETIRADO'
        });

    } catch (erro) {
        if (conexao) {
            await conexao.query('ROLLBACK');
        }

        console.error('Erro ao confirmar retirada:', erro);

        return res.status(500).json({
            mensagem: 'Erro ao confirmar retirada.'
        });

    } finally {
        if (conexao) {
            conexao.release();
        }
    }
}

// ==========================================
// EXPORTAR FUNÇÕES
// ==========================================
module.exports = {
    listarMinhas,
    listarTodas,
    cadastrar,
    buscarPorId,
    validarRetirada,
    cancelarRetirada,
    listarPendentesResponsavel,
    confirmarRetiradaResponsavel
};
