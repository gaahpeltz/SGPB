
const express = require('express');
const router = express.Router();

const {
    listarMinhas,
    listarTodas,
    cadastrar,
    buscarPorId,
    validarRetirada,
    cancelarRetirada,
    listarPendentesResponsavel,
    confirmarRetiradaResponsavel
} = require('../controllers/retiradaController');

const {
    autenticar,
    autorizarPerfis
} = require('../middlewares/authMiddleware');

// ==========================================
// RESPONSAVEL PELA RETIRADA
// ==========================================

// Listar pedidos aguardando retirada.
router.get(
    '/responsavel/pendentes',
    autenticar,
    autorizarPerfis('RESPONSAVEL_RETIRADA'),
    listarPendentesResponsavel
);

// Confirmar retirada de um pedido.
router.post(
    '/:id/confirmar',
    autenticar,
    autorizarPerfis('RESPONSAVEL_RETIRADA'),
    confirmarRetiradaResponsavel
);

// ==========================================
// COMPRADOR
// ==========================================

router.get(
    '/meus',
    autenticar,
    autorizarPerfis('COMPRADOR'),
    listarMinhas
);

// ==========================================
// ADMINISTRADOR
// ==========================================

router.post(
    '/validar',
    autenticar,
    autorizarPerfis('ADMINISTRADOR'),
    validarRetirada
);

router.get(
    '/',
    autenticar,
    autorizarPerfis('ADMINISTRADOR'),
    listarTodas
);

router.post(
    '/',
    autenticar,
    autorizarPerfis('ADMINISTRADOR'),
    cadastrar
);

router.patch(
    '/:id/cancelar',
    autenticar,
    autorizarPerfis('ADMINISTRADOR'),
    cancelarRetirada
);

// ==========================================
// CONSULTAR RETIRADA
// ==========================================

router.get(
    '/:id',
    autenticar,
    autorizarPerfis('ADMINISTRADOR', 'COMPRADOR'),
    buscarPorId
);

module.exports = router;
