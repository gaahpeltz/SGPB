const pool = require('../config/database');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const crypto = require('crypto');
const { enviarEmail } = require('../services/emailService');

require('dotenv').config();

// ======================================================
// LOGIN
// ======================================================

async function login(req, res) {
    try {
        const { identificador, senha } = req.body;

        if (!identificador || !senha) {
            return res.status(400).json({
                mensagem: 'Informe o usuário ou e-mail e a senha.'
            });
        }

        const resultado = await pool.query(
            `SELECT
                u.id,
                u.perfil_id,
                u.nome,
                u.email,
                u.login,
                u.senha_hash,
                u.ativo,
                p.nome AS perfil
             FROM app.usuario u
             INNER JOIN app.perfil_usuario p
                ON p.id = u.perfil_id
             WHERE LOWER(u.login) = LOWER($1)
                OR LOWER(u.email) = LOWER($1)
             LIMIT 1`,
            [identificador.trim()]
        );

        if (resultado.rows.length === 0) {
            return res.status(401).json({
                mensagem: 'Usuário ou senha inválidos.'
            });
        }

        const usuario = resultado.rows[0];

        if (!usuario.ativo) {
            return res.status(403).json({
                mensagem: 'Usuário inativo.'
            });
        }

        const senhaValida = await bcrypt.compare(
            senha,
            usuario.senha_hash
        );

        if (!senhaValida) {
            return res.status(401).json({
                mensagem: 'Usuário ou senha inválidos.'
            });
        }

        const token = jwt.sign(
            {
                id: usuario.id,
                perfil_id: usuario.perfil_id,
                perfil: usuario.perfil
            },
            process.env.JWT_SECRET,
            { expiresIn: '8h' }
        );

        return res.status(200).json({
            mensagem: 'Login realizado com sucesso.',
            token,
            usuario: {
                id: usuario.id,
                nome: usuario.nome,
                email: usuario.email,
                perfil: usuario.perfil
            }
        });

    } catch (erro) {
        console.error('Erro no login:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro interno ao realizar login.'
        });
    }
}

// ======================================================
// CADASTRAR COMPRADOR - CADASTRO PÚBLICO
// ======================================================

async function cadastrarUsuario(req, res) {
    try {
        const { nome, email, login, senha } = req.body;

        if (!nome || !email || !login || !senha) {
            return res.status(400).json({
                mensagem: 'Preencha todos os campos obrigatórios.'
            });
        }

        if (
            typeof nome !== 'string' ||
            typeof email !== 'string' ||
            typeof login !== 'string' ||
            typeof senha !== 'string'
        ) {
            return res.status(400).json({
                mensagem: 'Os dados informados são inválidos.'
            });
        }

        const nomeNormalizado = nome.trim();
        const emailNormalizado = email.trim().toLowerCase();
        const loginNormalizado = login.trim();

        if (nomeNormalizado.length < 3 || nomeNormalizado.length > 120) {
            return res.status(400).json({
                mensagem: 'O nome deve ter entre 3 e 120 caracteres.'
            });
        }

        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(emailNormalizado)) {
            return res.status(400).json({
                mensagem: 'Informe um e-mail válido.'
            });
        }

        if (!/^[a-zA-Z0-9._-]{4,30}$/.test(loginNormalizado)) {
            return res.status(400).json({
                mensagem: 'O login deve ter de 4 a 30 caracteres e pode conter letras, números, ponto, hífen e underline.'
            });
        }

        if (senha.length < 8) {
            return res.status(400).json({
                mensagem: 'A senha deve ter pelo menos 8 caracteres.'
            });
        }

        const existente = await pool.query(
            `SELECT id
             FROM app.usuario
             WHERE LOWER(email) = LOWER($1)
                OR LOWER(login) = LOWER($2)
             LIMIT 1`,
            [emailNormalizado, loginNormalizado]
        );

        if (existente.rows.length > 0) {
            return res.status(409).json({
                mensagem: 'Este e-mail ou login já está cadastrado.'
            });
        }

        const senhaHash = await bcrypt.hash(senha, 10);

        // O cadastro público sempre cria um COMPRADOR.
        const resultado = await pool.query(
            `INSERT INTO app.usuario (
                perfil_id,
                nome,
                email,
                login,
                senha_hash
             )
             SELECT
                p.id,
                $1,
                $2,
                $3,
                $4
             FROM app.perfil_usuario p
             WHERE UPPER(p.nome) = 'COMPRADOR'
             RETURNING id, nome, email, login`,
            [
                nomeNormalizado,
                emailNormalizado,
                loginNormalizado,
                senhaHash
            ]
        );

        if (resultado.rows.length === 0) {
            return res.status(500).json({
                mensagem: 'Perfil de comprador não encontrado no sistema.'
            });
        }

        return res.status(201).json({
            mensagem: 'Cadastro realizado com sucesso! Você já pode entrar.',
            usuario: resultado.rows[0]
        });

    } catch (erro) {
        console.error('Erro ao cadastrar usuário:', erro.message);

        if (erro.code === '23505') {
            return res.status(409).json({
                mensagem: 'Este e-mail ou login já está cadastrado.'
            });
        }

        return res.status(500).json({
            mensagem: 'Erro interno ao realizar cadastro.'
        });
    }
}

// ======================================================
// LISTAR PERFIS DISPONÍVEIS
// ======================================================

async function listarPerfis(req, res) {
    try {
        const resultado = await pool.query(
            `SELECT id, nome
             FROM app.perfil_usuario
             ORDER BY id`
        );

        return res.status(200).json({
            perfis: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar perfis:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro ao listar perfis.'
        });
    }
}

// ======================================================
// LISTAR USUÁRIOS
// ======================================================

async function listarUsuarios(req, res) {
    try {
        const resultado = await pool.query(
            `SELECT
                u.id,
                u.nome,
                u.email,
                u.login,
                u.ativo,
                p.nome AS perfil
             FROM app.usuario u
             INNER JOIN app.perfil_usuario p
                ON p.id = u.perfil_id
             ORDER BY u.id DESC`
        );

        return res.status(200).json({
            usuarios: resultado.rows
        });

    } catch (erro) {
        console.error('Erro ao listar usuários:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro ao listar usuários.'
        });
    }
}

// ======================================================
// CADASTRAR USUÁRIO PELO ADMINISTRADOR
// ======================================================

async function cadastrarUsuarioAdmin(req, res) {
    try {
        const { nome, email, login, senha, perfil } = req.body;

        if (!nome || !email || !login || !senha || !perfil) {
            return res.status(400).json({
                mensagem: 'Preencha todos os campos obrigatórios.'
            });
        }

        if (
            typeof nome !== 'string' ||
            typeof email !== 'string' ||
            typeof login !== 'string' ||
            typeof senha !== 'string' ||
            typeof perfil !== 'string'
        ) {
            return res.status(400).json({
                mensagem: 'Os dados informados são inválidos.'
            });
        }

        const nomeNormalizado = nome.trim();
        const emailNormalizado = email.trim().toLowerCase();
        const loginNormalizado = login.trim();
        const perfilNormalizado = perfil.trim().toUpperCase();

        if (nomeNormalizado.length < 3 || nomeNormalizado.length > 120) {
            return res.status(400).json({
                mensagem: 'O nome deve ter entre 3 e 120 caracteres.'
            });
        }

        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(emailNormalizado)) {
            return res.status(400).json({
                mensagem: 'Informe um e-mail válido.'
            });
        }

        if (!/^[a-zA-Z0-9._-]{4,30}$/.test(loginNormalizado)) {
            return res.status(400).json({
                mensagem: 'O login deve ter de 4 a 30 caracteres e pode conter letras, números, ponto, hífen e underline.'
            });
        }

        if (senha.length < 8) {
            return res.status(400).json({
                mensagem: 'A senha deve ter pelo menos 8 caracteres.'
            });
        }

        const perfilResultado = await pool.query(
            `SELECT id, nome
             FROM app.perfil_usuario
             WHERE UPPER(nome) = $1
             LIMIT 1`,
            [perfilNormalizado]
        );

        if (perfilResultado.rows.length === 0) {
            return res.status(400).json({
                mensagem: 'O perfil selecionado não existe.'
            });
        }

        const existente = await pool.query(
            `SELECT id
             FROM app.usuario
             WHERE LOWER(email) = LOWER($1)
                OR LOWER(login) = LOWER($2)
             LIMIT 1`,
            [emailNormalizado, loginNormalizado]
        );

        if (existente.rows.length > 0) {
            return res.status(409).json({
                mensagem: 'Este e-mail ou login já está cadastrado.'
            });
        }

        const senhaHash = await bcrypt.hash(senha, 10);

        const resultado = await pool.query(
            `INSERT INTO app.usuario (
                perfil_id,
                nome,
                email,
                login,
                senha_hash
             )
             VALUES ($1, $2, $3, $4, $5)
             RETURNING id, nome, email, login, perfil_id, ativo`,
            [
                perfilResultado.rows[0].id,
                nomeNormalizado,
                emailNormalizado,
                loginNormalizado,
                senhaHash
            ]
        );

        return res.status(201).json({
            mensagem: 'Usuário cadastrado com sucesso!',
            usuario: {
                ...resultado.rows[0],
                perfil: perfilResultado.rows[0].nome
            }
        });

    } catch (erro) {
        console.error('Erro ao cadastrar usuário pelo administrador:', erro.message);

        if (erro.code === '23505') {
            return res.status(409).json({
                mensagem: 'Este e-mail ou login já está cadastrado.'
            });
        }

        return res.status(500).json({
            mensagem: 'Erro interno ao cadastrar usuário.'
        });
    }
}

// ======================================================
// SOLICITAR RECUPERAÇÃO DE SENHA
// ======================================================

async function recuperarSenha(req, res) {
    const client = await pool.connect();

    try {
        const { email } = req.body;

        if (!email || typeof email !== 'string' || !email.trim()) {
            return res.status(400).json({
                mensagem: 'Informe seu e-mail.'
            });
        }

        const emailNormalizado = email.trim().toLowerCase();

        const resultado = await client.query(
            `SELECT id, nome, email
             FROM app.usuario
             WHERE LOWER(email) = $1
               AND ativo = TRUE
             LIMIT 1`,
            [emailNormalizado]
        );

        if (resultado.rows.length === 0) {
            return res.status(200).json({
                mensagem: 'Se o e-mail estiver cadastrado, você receberá um código de recuperação.'
            });
        }

        const usuario = resultado.rows[0];

        const codigo = crypto.randomInt(100000, 1000000).toString();

        const codigoHash = crypto
            .createHash('sha256')
            .update(codigo)
            .digest('hex');

        await client.query('BEGIN');

        await client.query(
            `UPDATE app.recuperacao_senha
             SET usado_em = NOW()
             WHERE usuario_id = $1
               AND usado_em IS NULL`,
            [usuario.id]
        );

        await client.query(
            `INSERT INTO app.recuperacao_senha
                (usuario_id, codigo_hash, expira_em)
             VALUES
                ($1, $2, NOW() + INTERVAL '15 minutes')`,
            [usuario.id, codigoHash]
        );

        await client.query('COMMIT');

        try {
            await enviarEmail({
                para: usuario.email,
                assunto: 'Recuperação de senha - SGPB ABADEUS',
                texto:
                    `Olá, ${usuario.nome}!\n\n` +
                    `Seu código de recuperação é: ${codigo}\n\n` +
                    `Ele é válido por 15 minutos.\n` +
                    `Se você não solicitou essa recuperação, ignore este e-mail.`,
                html: `
                    <div style="font-family: Arial, sans-serif; max-width: 500px; margin: auto;">
                        <h2 style="color: #173B68;">SGPB - ABADEUS</h2>
                        <p>Olá, ${usuario.nome}!</p>
                        <p>Recebemos uma solicitação para recuperar sua senha.</p>
                        <p>Seu código de recuperação é:</p>
                        <div style="
                            background: #f0f4f8;
                            padding: 20px;
                            text-align: center;
                            font-size: 32px;
                            font-weight: bold;
                            letter-spacing: 8px;
                            color: #173B68;
                            border-radius: 8px;
                        ">
                            ${codigo}
                        </div>
                        <p>O código é válido por <strong>15 minutos</strong>.</p>
                        <p>Se você não solicitou essa recuperação, ignore este e-mail.</p>
                        <hr>
                        <p style="color: #777; font-size: 12px;">
                            Sistema de Gestão da Paella Beneficente - ABADEUS
                        </p>
                    </div>
                `
            });

        } catch (erroEmail) {
            console.error('Erro ao enviar e-mail de recuperação:', erroEmail.message);

            await pool.query(
                `UPDATE app.recuperacao_senha
                 SET usado_em = NOW()
                 WHERE usuario_id = $1
                   AND codigo_hash = $2
                   AND usado_em IS NULL`,
                [usuario.id, codigoHash]
            );

            return res.status(500).json({
                mensagem: 'Não foi possível enviar o e-mail agora. Tente novamente.'
            });
        }

        return res.status(200).json({
            mensagem: 'Se o e-mail estiver cadastrado, você receberá um código de recuperação.'
        });

    } catch (erro) {
        try {
            await client.query('ROLLBACK');
        } catch (_) {}

        console.error('Erro na recuperação de senha:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro interno ao solicitar recuperação de senha.'
        });

    } finally {
        client.release();
    }
}

// ======================================================
// REDEFINIR SENHA
// ======================================================

async function redefinirSenha(req, res) {
    const client = await pool.connect();

    try {
        const { email, codigo, novaSenha } = req.body;

        if (
            !email ||
            typeof email !== 'string' ||
            !codigo ||
            !novaSenha
        ) {
            return res.status(400).json({
                mensagem: 'Informe o e-mail, o código e a nova senha.'
            });
        }

        if (!/^\d{6}$/.test(String(codigo))) {
            return res.status(400).json({
                mensagem: 'O código deve conter seis números.'
            });
        }

        if (typeof novaSenha !== 'string' || novaSenha.length < 8) {
            return res.status(400).json({
                mensagem: 'A nova senha deve ter pelo menos 8 caracteres.'
            });
        }

        const emailNormalizado = email.trim().toLowerCase();

        await client.query('BEGIN');

        const resultado = await client.query(
            `SELECT
                r.id AS recuperacao_id,
                r.codigo_hash,
                u.id AS usuario_id
             FROM app.recuperacao_senha r
             INNER JOIN app.usuario u
                ON u.id = r.usuario_id
             WHERE LOWER(u.email) = $1
               AND u.ativo = TRUE
               AND r.usado_em IS NULL
               AND r.expira_em > NOW()
             ORDER BY r.criado_em DESC
             LIMIT 1
             FOR UPDATE OF r`,
            [emailNormalizado]
        );

        if (resultado.rows.length === 0) {
            await client.query('ROLLBACK');

            return res.status(400).json({
                mensagem: 'Código inválido ou expirado.'
            });
        }

        const recuperacao = resultado.rows[0];

        const codigoInformadoHash = crypto
            .createHash('sha256')
            .update(String(codigo))
            .digest('hex');

        const hashBanco = Buffer.from(recuperacao.codigo_hash, 'hex');
        const hashInformado = Buffer.from(codigoInformadoHash, 'hex');

        const codigoValido =
            hashBanco.length === hashInformado.length &&
            crypto.timingSafeEqual(hashBanco, hashInformado);

        if (!codigoValido) {
            await client.query('ROLLBACK');

            return res.status(400).json({
                mensagem: 'Código inválido ou expirado.'
            });
        }

        const novaSenhaHash = await bcrypt.hash(novaSenha, 10);

        await client.query(
            `UPDATE app.usuario
             SET senha_hash = $1,
                 atualizado_em = NOW()
             WHERE id = $2`,
            [novaSenhaHash, recuperacao.usuario_id]
        );

        await client.query(
            `UPDATE app.recuperacao_senha
             SET usado_em = NOW()
             WHERE id = $1`,
            [recuperacao.recuperacao_id]
        );

        await client.query(
            `UPDATE app.recuperacao_senha
             SET usado_em = NOW()
             WHERE usuario_id = $1
               AND usado_em IS NULL`,
            [recuperacao.usuario_id]
        );

        await client.query('COMMIT');

        return res.status(200).json({
            mensagem: 'Senha redefinida com sucesso. Você já pode entrar com sua nova senha.'
        });

    } catch (erro) {
        try {
            await client.query('ROLLBACK');
        } catch (_) {}

        console.error('Erro ao redefinir senha:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro interno ao redefinir senha.'
        });

    } finally {
        client.release();
    }
}

// ======================================================
// EXPORTAÇÕES
// ======================================================
// ======================================================
// EDITAR USUÁRIO PELO ADMINISTRADOR
// ======================================================

async function editarUsuarioAdmin(req, res) {
    try {
        const { id } = req.params;
        const { nome, email, login, perfil } = req.body;

        if (!nome || !email || !login || !perfil) {
            return res.status(400).json({
                mensagem: 'Preencha todos os campos obrigatórios.'
            });
        }

        if (
            typeof nome !== 'string' ||
            typeof email !== 'string' ||
            typeof login !== 'string' ||
            typeof perfil !== 'string'
        ) {
            return res.status(400).json({
                mensagem: 'Os dados informados são inválidos.'
            });
        }

        const nomeNormalizado = nome.trim();
        const emailNormalizado = email.trim().toLowerCase();
        const loginNormalizado = login.trim();
        const perfilNormalizado = perfil.trim().toUpperCase();

        if (nomeNormalizado.length < 3 || nomeNormalizado.length > 120) {
            return res.status(400).json({
                mensagem: 'O nome deve ter entre 3 e 120 caracteres.'
            });
        }

        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(emailNormalizado)) {
            return res.status(400).json({
                mensagem: 'Informe um e-mail válido.'
            });
        }

        if (!/^[a-zA-Z0-9._-]{4,30}$/.test(loginNormalizado)) {
            return res.status(400).json({
                mensagem: 'O login deve ter de 4 a 30 caracteres.'
            });
        }

        const perfilResultado = await pool.query(
            `SELECT id, nome
             FROM app.perfil_usuario
             WHERE UPPER(nome) = $1
             LIMIT 1`,
            [perfilNormalizado]
        );

        if (perfilResultado.rows.length === 0) {
            return res.status(400).json({
                mensagem: 'O perfil selecionado não existe.'
            });
        }

        const duplicado = await pool.query(
            `SELECT id
             FROM app.usuario
             WHERE (LOWER(email) = $1 OR LOWER(login) = $2)
               AND id <> $3
             LIMIT 1`,
            [emailNormalizado, loginNormalizado, id]
        );

        if (duplicado.rows.length > 0) {
            return res.status(409).json({
                mensagem: 'Este e-mail ou login já pertence a outro usuário.'
            });
        }

        if (id === req.usuario.id && perfilNormalizado !== 'ADMINISTRADOR') {
            return res.status(400).json({
                mensagem: 'Você não pode alterar seu próprio perfil de administrador.'
            });
        }

        const resultado = await pool.query(
            `UPDATE app.usuario
             SET nome = $1,
                 email = $2,
                 login = $3,
                 perfil_id = $4,
                 atualizado_em = NOW()
             WHERE id = $5
             RETURNING id, nome, email, login, perfil_id, ativo`,
            [
                nomeNormalizado,
                emailNormalizado,
                loginNormalizado,
                perfilResultado.rows[0].id,
                id
            ]
        );

        if (resultado.rows.length === 0) {
            return res.status(404).json({
                mensagem: 'Usuário não encontrado.'
            });
        }

        return res.status(200).json({
            mensagem: 'Usuário atualizado com sucesso!',
            usuario: {
                ...resultado.rows[0],
                perfil: perfilResultado.rows[0].nome
            }
        });

    } catch (erro) {
        console.error('Erro ao editar usuário:', erro.message);

        if (erro.code === '23505') {
            return res.status(409).json({
                mensagem: 'Este e-mail ou login já está cadastrado.'
            });
        }

        return res.status(500).json({
            mensagem: 'Erro interno ao editar usuário.'
        });
    }
}

// ======================================================
// ALTERAR STATUS DO USUÁRIO PELO ADMINISTRADOR
// ======================================================

async function alterarStatusUsuarioAdmin(req, res) {
    try {
        const { id } = req.params;
        const { ativo } = req.body;

        if (typeof ativo !== 'boolean') {
            return res.status(400).json({
                mensagem: 'Informe se o usuário deve ficar ativo ou inativo.'
            });
        }

        if (id === req.usuario.id && ativo === false) {
            return res.status(400).json({
                mensagem: 'Você não pode desativar sua própria conta.'
            });
        }

        const resultado = await pool.query(
            `UPDATE app.usuario
             SET ativo = $1,
                 atualizado_em = NOW()
             WHERE id = $2
             RETURNING id, nome, email, login, ativo`,
            [ativo, id]
        );

        if (resultado.rows.length === 0) {
            return res.status(404).json({
                mensagem: 'Usuário não encontrado.'
            });
        }

        return res.status(200).json({
            mensagem: ativo
                ? 'Usuário ativado com sucesso!'
                : 'Usuário desativado com sucesso!',
            usuario: resultado.rows[0]
        });

    } catch (erro) {
        console.error('Erro ao alterar status do usuário:', erro.message);

        return res.status(500).json({
            mensagem: 'Erro interno ao alterar status do usuário.'
        });
    }
}

module.exports = {
    login,
    recuperarSenha,
    redefinirSenha,
    cadastrarUsuario,
    listarPerfis,
    listarUsuarios,
    cadastrarUsuarioAdmin,
    editarUsuarioAdmin,
    alterarStatusUsuarioAdmin
};