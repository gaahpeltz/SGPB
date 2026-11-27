
const express = require('express');
const router = express.Router();

const {
    listarMeus,
    cadastrar,
    listarTodos,
    atualizarStatus
} = require('../controllers/pagamentoController');

const {
    autenticar,
    autorizarPerfis
} = require('../middlewares/authMiddleware');

// Comprador: listar seus pagamentos.
router.get(
    '/meus',
    autenticar,
    autorizarPerfis('COMPRADOR'),
    listarMeus
);

// Comprador: cadastrar pagamento.
router.post(
    '/',
    autenticar,
    autorizarPerfis('COMPRADOR'),
    cadastrar
);

// Administrador: listar todos os pagamentos.
router.get(
    '/',
    autenticar,
    autorizarPerfis('ADMINISTRADOR', 'ATENDENTE'),
    listarTodos
);

// Administrador: atualizar status do pagamento.
router.patch(
    '/:id/status',
    autenticar,
    autorizarPerfis('ADMINISTRADOR', 'ATENDENTE'),
    atualizarStatus
);

module.exports = router;
