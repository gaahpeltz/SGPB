
const pool = require('../config/database');
const bcrypt = require('bcryptjs');

// Cadastra um novo comprador
async function cadastrar(req, res) {
    try {
        const { nome, email, telefone, senha } = req.body;

        // Validação dos campos obrigatórios
        if (!nome || !email || !senha) {
            return res.status(400).json({
                mensagem: 'Nome, e-mail e senha são obrigatórios.'
            });
        }

        if (senha.length < 8) {
            return res.status(400).json({
                mensagem: 'A senha deve ter pelo menos 8 caracteres.'
            });
        }

        const emailNormalizado = email.trim().toLowerCase();

        // Verifica se o e-mail já está cadastrado
        const existente = await pool.query(
            'SELECT id FROM usuario WHERE LOWER(email) = $1 LIMIT 1',
            [emailNormalizado]
        );

        if (existente.rows.length > 0) {
            return res.status(409).json({
                mensagem: 'Este e-mail já está cadastrado.'
            });
        }

        // Gera o hash da senha
        const senhaHash = await bcrypt.hash(senha, 12);

        // Cria o comprador com perfil 2
        const resultado = await pool.query(
            `INSERT INTO usuario
                (perfil_id, nome, email, telefone, senha_hash)
             VALUES ($1, $2, $3, $4, $5)
             RETURNING id, nome, email, telefone, ativo, criado_em`,
            [
                2,
                nome.trim(),
                emailNormalizado,
                telefone ? telefone.trim() : null,
                senhaHash
            ]
        );

        return res.status(201).json({
            mensagem: 'Cadastro realizado com sucesso.',
            usuario: resultado.rows[0]
        });

    } catch (erro) {
        console.error('Erro no cadastro:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro interno ao realizar cadastro.'
        });
    }
}

module.exports = { cadastrar };
