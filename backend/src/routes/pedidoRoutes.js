const express = require('express');
const router = express.Router();

const {
    listar,
    listarTodos,
    cadastrar,
    atualizarStatus
} = require('../controllers/pedidoController');

const {
    autenticar,
    autorizarPerfis
} = require('../middlewares/authMiddleware');

// ==================================================
// COMPRADOR - CONSULTAR SEUS PRÓPRIOS PEDIDOS
// ==================================================
router.get(
    '/',
    autenticar,
    autorizarPerfis('COMPRADOR'),
    listar
);

// ==================================================
// ADMINISTRADOR E ATENDENTE - VISUALIZAR TODOS OS PEDIDOS
// ==================================================
router.get(
    '/admin',
    autenticar,
    autorizarPerfis('ADMINISTRADOR', 'ATENDENTE'),
    listarTodos
);

// ==================================================
// COMPRADOR - CADASTRAR PEDIDO
// ==================================================
router.post(
    '/',
    autenticar,
    autorizarPerfis('COMPRADOR'),
    cadastrar
);

// ==================================================
// ADMINISTRADOR - ALTERAR STATUS DO PEDIDO
// ==================================================
router.patch(
    '/:id/status',
    autenticar,
    autorizarPerfis('ADMINISTRADOR'),
    atualizarStatus
);

// ==================================================
// EXPORTAR ROTAS
// ==================================================
module.exports = router;