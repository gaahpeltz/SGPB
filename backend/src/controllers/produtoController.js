
const pool = require('../config/database');

// Lista os produtos de um evento
async function listar(req, res) {
    try {
        const { evento_id } = req.params;

        const resultado = await pool.query(
            `SELECT *
             FROM produto
             WHERE evento_id = $1
             ORDER BY criado_em DESC`,
            [evento_id]
        );

        return res.status(200).json({
            total: resultado.rows.length,
            produtos: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar produtos:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro ao consultar os produtos.'
        });
    }
}

// Cadastra um produto em um evento
async function cadastrar(req, res) {
    try {
        const {
            evento_id,
            nome,
            descricao,
            preco,
            unidade,
            imagem_url
        } = req.body;

        if (!evento_id || !nome || preco === undefined || preco === null || preco === '') {
            return res.status(400).json({
                mensagem: 'Evento, nome e preço são obrigatórios.'
            });
        }

        const precoNumerico = Number(preco);

        if (!Number.isFinite(precoNumerico) || precoNumerico < 0) {
            return res.status(400).json({
                mensagem: 'Informe um preço válido e maior ou igual a zero.'
            });
        }

        const resultado = await pool.query(
            `INSERT INTO produto
                (evento_id, nome, descricao, preco, unidade, imagem_url)
             VALUES ($1, $2, $3, $4, $5, $6)
             RETURNING *`,
            [
                evento_id,
                nome.trim(),
                descricao || null,
                precoNumerico,
                unidade || 'UNIDADE',
                imagem_url || null
            ]
        );

        return res.status(201).json({
            mensagem: 'Produto cadastrado com sucesso.',
            produto: resultado.rows[0]
        });

    } catch (erro) {
        console.error('Erro ao cadastrar produto:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro interno ao cadastrar produto.'
        });
    }
}

module.exports = {
    listar,
    cadastrar
};
