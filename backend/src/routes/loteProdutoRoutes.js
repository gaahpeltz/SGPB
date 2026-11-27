
const express = require('express');
const router = express.Router();

const {
    listar,
    cadastrar
} = require('../controllers/loteProdutoController');

const {
    autenticar,
    autorizarPerfis
} = require('../middlewares/authMiddleware');

// Lista os produtos de um lote
router.get(
    '/lote/:lote_id',
    autenticar,
    listar
);

// Associa produto ao lote: somente administrador
router.post(
    '/',
    autenticar,
    autorizarPerfis('ADMINISTRADOR', 'ORGANIZADOR'),
    cadastrar
);

module.exports = router;
