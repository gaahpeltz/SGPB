
const express = require('express');
const router = express.Router();

const {
    login,
    recuperarSenha,
    redefinirSenha,
    cadastrarUsuario,
    listarPerfis,
    listarUsuarios,
    cadastrarUsuarioAdmin,
    editarUsuarioAdmin,
    alterarStatusUsuarioAdmin
} = require('../controllers/authController');

const {
    autenticar,
    autorizarPerfis
} = require('../middlewares/authMiddleware');

// ======================================================
// ROTAS PÚBLICAS
// ======================================================

router.post('/login', login);
router.post('/cadastro', cadastrarUsuario);
router.post('/recuperar-senha', recuperarSenha);
router.post('/redefinir-senha', redefinirSenha);

// ======================================================
// ROTAS EXCLUSIVAS DO ADMINISTRADOR
// ======================================================

router.get(
    '/admin/perfis',
    autenticar,
    autorizarPerfis('ADMINISTRADOR'),
    listarPerfis
);

router.get(
    '/admin/usuarios',
    autenticar,
    autorizarPerfis('ADMINISTRADOR'),
    listarUsuarios
);

router.post(
    '/admin/usuarios',
    autenticar,
    autorizarPerfis('ADMINISTRADOR'),
    cadastrarUsuarioAdmin
);

router.put(
    '/admin/usuarios/:id',
    autenticar,
    autorizarPerfis('ADMINISTRADOR'),
    editarUsuarioAdmin
);

router.patch(
    '/admin/usuarios/:id/status',
    autenticar,
    autorizarPerfis('ADMINISTRADOR'),
    alterarStatusUsuarioAdmin
);

// ======================================================
// OUTRAS ROTAS PROTEGIDAS
// ======================================================

router.get('/me', autenticar, (req, res) => {
    return res.status(200).json({
        mensagem: 'Usuário autenticado.',
        usuario: req.usuario
    });
});

router.get(
    '/admin',
    autenticar,
    autorizarPerfis('ADMINISTRADOR'),
    (req, res) => {
        return res.status(200).json({
            mensagem: 'Acesso administrativo autorizado.'
        });
    }
);

module.exports = router;
