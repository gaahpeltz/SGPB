
const pool = require('../config/database');

// Lista os produtos associados a um lote
async function listar(req, res) {
    try {
        const { lote_id } = req.params;

        const resultado = await pool.query(
            `SELECT
                lp.id,
                lp.lote_id,
                lp.produto_id,
                p.nome AS produto,
                p.descricao,
                p.imagem_url,
                lp.preco,
                lp.quantidade_total,
                lp.quantidade_disponivel
             FROM lote_produto lp
             INNER JOIN produto p ON p.id = lp.produto_id
             WHERE lp.lote_id = $1
             ORDER BY p.nome`,
            [lote_id]
        );

        return res.status(200).json({
            total: resultado.rows.length,
            produtos: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar produtos do lote:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro ao consultar os produtos do lote.'
        });
    }
}

// Associa um produto a um lote
async function cadastrar(req, res) {
    try {
        const {
            lote_id,
            produto_id,
            preco,
            quantidade_total
        } = req.body;

        if (
            !lote_id ||
            !produto_id ||
            preco === undefined ||
            preco === null ||
            preco === '' ||
            quantidade_total === undefined ||
            quantidade_total === null ||
            quantidade_total === ''
        ) {
            return res.status(400).json({
                mensagem: 'Lote, produto, preço e quantidade são obrigatórios.'
            });
        }

        const precoNumerico = Number(preco);
        const quantidade = Number(quantidade_total);

        if (!Number.isFinite(precoNumerico) || precoNumerico < 0) {
            return res.status(400).json({
                mensagem: 'Informe um preço válido e maior ou igual a zero.'
            });
        }

        if (!Number.isInteger(quantidade) || quantidade < 0) {
            return res.status(400).json({
                mensagem: 'Informe uma quantidade inteira maior ou igual a zero.'
            });
        }

        const resultado = await pool.query(
            `INSERT INTO lote_produto
                (lote_id, produto_id, preco, quantidade_total, quantidade_disponivel)
             VALUES ($1, $2, $3, $4, $4)
             RETURNING *`,
            [
                lote_id,
                produto_id,
                precoNumerico,
                quantidade
            ]
        );

        return res.status(201).json({
            mensagem: 'Produto associado ao lote com sucesso.',
            lote_produto: resultado.rows[0]
        });

    } catch (erro) {
        if (erro.code === '23505') {
            return res.status(409).json({
                mensagem: 'Este produto já está associado a este lote.'
            });
        }

        console.error('Erro ao associar produto ao lote:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro interno ao associar produto ao lote.'
        });
    }
}

module.exports = {
    listar,
    cadastrar
};
