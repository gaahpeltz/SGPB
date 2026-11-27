
const pool = require('../config/database');

// Lista os lotes de um evento
async function listar(req, res) {
    try {
        const { evento_id } = req.params;

        const resultado = await pool.query(
            `SELECT *
             FROM lote
             WHERE evento_id = $1
             ORDER BY data_inicio DESC`,
            [evento_id]
        );

        return res.status(200).json({
            total: resultado.rows.length,
            lotes: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar lotes:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro ao consultar os lotes.'
        });
    }
}

// Cadastra um novo lote
async function cadastrar(req, res) {
    try {
        const {
            evento_id,
            nome,
            data_inicio,
            data_fim
        } = req.body;

        if (!evento_id || !nome || !data_inicio || !data_fim) {
            return res.status(400).json({
                mensagem: 'Evento, nome e período do lote são obrigatórios.'
            });
        }

        const inicio = new Date(data_inicio);
        const fim = new Date(data_fim);

        if (
            Number.isNaN(inicio.getTime()) ||
            Number.isNaN(fim.getTime()) ||
            fim <= inicio
        ) {
            return res.status(400).json({
                mensagem: 'Informe um período válido. A data final deve ser posterior à inicial.'
            });
        }

        const resultado = await pool.query(
            `INSERT INTO lote
                (evento_id, nome, data_inicio, data_fim)
             VALUES ($1, $2, $3, $4)
             RETURNING *`,
            [
                evento_id,
                nome.trim(),
                data_inicio,
                data_fim
            ]
        );

        return res.status(201).json({
            mensagem: 'Lote cadastrado com sucesso.',
            lote: resultado.rows[0]
        });

    } catch (erro) {
        console.error('Erro ao cadastrar lote:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro interno ao cadastrar lote.'
        });
    }
}

module.exports = {
    listar,
    cadastrar
};
