
const express = require('express');
const router = express.Router();

const {
    listar,
    cadastrar,
    atualizar,
    atualizarStatus
} = require('../controllers/eventoController');

const {
    autenticar,
    autorizarPerfis
} = require('../middlewares/authMiddleware');

const permitirGestao = autorizarPerfis(
    'ADMINISTRADOR',
    'ORGANIZADOR'
);

// Listar eventos: usuários autenticados
router.get(
    '/',
    autenticar,
    listar
);

// Criar evento
router.post(
    '/',
    autenticar,
    permitirGestao,
    cadastrar
);

// Editar evento
router.put(
    '/:id',
    autenticar,
    permitirGestao,
    atualizar
);

// Alterar status
router.patch(
    '/:id/status',
    autenticar,
    permitirGestao,
    atualizarStatus
);

module.exports = router;
