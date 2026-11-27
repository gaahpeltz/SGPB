
const jwt = require('jsonwebtoken');
const pool = require('../config/database');

// Verifica se o usuário está autenticado
function autenticar(req, res, next) {
    try {
        const autorizacao = req.headers.authorization;

        if (!autorizacao || !autorizacao.startsWith('Bearer ')) {
            return res.status(401).json({
                mensagem: 'Acesso não autorizado. Token não informado.'
            });
        }

        const token = autorizacao.split(' ')[1];

        const dados = jwt.verify(token, process.env.JWT_SECRET);

        req.usuario = dados;

        next();

    } catch (erro) {
        return res.status(401).json({
            mensagem: 'Token inválido ou expirado.'
        });
    }
}

// Normaliza o nome dos perfis
function normalizarPerfil(perfil) {
    return String(perfil || '')
        .trim()
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .toUpperCase();
}

// Permite acesso somente aos perfis informados
function autorizarPerfis(...perfisPermitidos) {
    return async (req, res, next) => {
        try {

            if (!req.usuario?.id) {
                return res.status(401).json({
                    mensagem: 'Sessão inválida. Entre novamente.'
                });
            }

            // Consulta o perfil atual no banco de dados
            const resultado = await pool.query(
                `SELECT p.nome AS perfil
                 FROM app.usuario u
                 INNER JOIN app.perfil_usuario p
                    ON p.id = u.perfil_id
                 WHERE u.id = $1::uuid
                   AND u.ativo = TRUE`,
                [req.usuario.id]
            );

            if (resultado.rows.length === 0) {
                return res.status(401).json({
                    mensagem: 'Usuário inativo ou não encontrado. Entre novamente.'
                });
            }

            // Obtém e normaliza o perfil atual
            const perfilAtual = normalizarPerfil(
                resultado.rows[0].perfil
            );

            req.usuario.perfil = perfilAtual;

            // Normaliza os perfis autorizados
            const perfisNormalizados = perfisPermitidos.map(
                perfil => normalizarPerfil(perfil)
            );

            // Registra informações para diagnóstico
            console.log('Perfil do usuário:', perfilAtual);
            console.log('Perfis permitidos:', perfisNormalizados);

            // Verifica a autorização
            if (!perfisNormalizados.includes(perfilAtual)) {
                return res.status(403).json({
                    mensagem: 'Você não tem permissão para acessar este recurso.'
                });
            }

            return next();

        } catch (erro) {
            console.error(
                'Erro ao validar permissões:',
                erro
            );

            return res.status(500).json({
                mensagem: 'Não foi possível validar suas permissões.'
            });
        }
    };
}

// Exporta as funções
module.exports = {
    autenticar,
    autorizarPerfis
};
