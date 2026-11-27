
const express = require('express');
const router = express.Router();

const {
    listar,
    cadastrar
} = require('../controllers/loteController');

const {
    autenticar,
    autorizarPerfis
} = require('../middlewares/authMiddleware');

// Lista os lotes de um evento
router.get(
    '/evento/:evento_id',
    autenticar,
    listar
);

// Cadastra lote: somente administrador
router.post(
    '/',
    autenticar,
    autorizarPerfis('ADMINISTRADOR', 'ORGANIZADOR'),
    cadastrar
);

module.exports = router;
