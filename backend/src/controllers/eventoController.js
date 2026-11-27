
const pool = require('../config/database');

// Lista todos os eventos
async function listar(req, res) {
    try {
        const resultado = await pool.query(
            `SELECT
                id,
                nome,
                descricao,
                data_evento,
                local,
                endereco,
                imagem_url,
                status,
                criado_em,
                atualizado_em
             FROM evento
             ORDER BY data_evento DESC`
        );

        return res.status(200).json({
            total: resultado.rows.length,
            eventos: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar eventos:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro ao consultar os eventos.'
        });
    }
}

// Cadastra um novo evento
async function cadastrar(req, res) {
    try {
        const {
            nome,
            descricao,
            data_evento,
            local,
            endereco,
            imagem_url
        } = req.body;

        if (!nome || !data_evento || !local) {
            return res.status(400).json({
                mensagem: 'Nome, data do evento e local são obrigatórios.'
            });
        }

        const dataValida = new Date(data_evento);

        if (Number.isNaN(dataValida.getTime())) {
            return res.status(400).json({
                mensagem: 'Informe uma data válida para o evento.'
            });
        }

        const resultado = await pool.query(
            `INSERT INTO evento
                (nome, descricao, data_evento, local, endereco, imagem_url)
             VALUES ($1, $2, $3, $4, $5, $6)
             RETURNING *`,
            [
                nome.trim(),
                descricao || null,
                data_evento,
                local.trim(),
                endereco || null,
                imagem_url || null
            ]
        );

        return res.status(201).json({
            mensagem: 'Evento cadastrado com sucesso.',
            evento: resultado.rows[0]
        });

    } catch (erro) {
        console.error('Erro ao cadastrar evento:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro interno ao cadastrar evento.'
        });
    }
}

// Edita os dados de um evento
async function atualizar(req, res) {
    try {
        const { id } = req.params;

        const {
            nome,
            descricao,
            data_evento,
            local,
            endereco,
            imagem_url
        } = req.body;

        if (!nome || !data_evento || !local) {
            return res.status(400).json({
                mensagem: 'Nome, data do evento e local são obrigatórios.'
            });
        }

        const dataValida = new Date(data_evento);

        if (Number.isNaN(dataValida.getTime())) {
            return res.status(400).json({
                mensagem: 'Informe uma data válida para o evento.'
            });
        }

        const resultado = await pool.query(
            `UPDATE evento
             SET
                nome = $1,
                descricao = $2,
                data_evento = $3,
                local = $4,
                endereco = $5,
                imagem_url = $6,
                atualizado_em = CURRENT_TIMESTAMP
             WHERE id = $7
             RETURNING *`,
            [
                nome.trim(),
                descricao || null,
                data_evento,
                local.trim(),
                endereco || null,
                imagem_url || null,
                id
            ]
        );

        if (resultado.rows.length === 0) {
            return res.status(404).json({
                mensagem: 'Evento não encontrado.'
            });
        }

        return res.status(200).json({
            mensagem: 'Evento atualizado com sucesso.',
            evento: resultado.rows[0]
        });

    } catch (erro) {
        console.error('Erro ao atualizar evento:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro interno ao atualizar evento.'
        });
    }
}

// Altera o status de um evento
async function atualizarStatus(req, res) {
    try {
        const { id } = req.params;
        const { status } = req.body;

        const statusPermitidos = [
            'RASCUNHO',
            'ABERTO',
            'ENCERRADO',
            'CANCELADO'
        ];

        if (!status || !statusPermitidos.includes(status)) {
            return res.status(400).json({
                mensagem: 'Status inválido.',
                statusPermitidos
            });
        }

        const resultado = await pool.query(
            `UPDATE evento
             SET
                status = $1,
                atualizado_em = CURRENT_TIMESTAMP
             WHERE id = $2
             RETURNING *`,
            [status, id]
        );

        if (resultado.rows.length === 0) {
            return res.status(404).json({
                mensagem: 'Evento não encontrado.'
            });
        }

        return res.status(200).json({
            mensagem: 'Status do evento atualizado com sucesso.',
            evento: resultado.rows[0]
        });

    } catch (erro) {
        console.error('Erro ao alterar status do evento:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro interno ao alterar status do evento.'
        });
    }
}

module.exports = {
    listar,
    cadastrar,
    atualizar,
    atualizarStatus
};
