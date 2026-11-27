
const express = require('express');
const router = express.Router();

const {
    listar,
    cadastrar
} = require('../controllers/produtoController');

const {
    autenticar,
    autorizarPerfis
} = require('../middlewares/authMiddleware');

// Lista produtos de um evento
router.get(
    '/evento/:evento_id',
    autenticar,
    listar
);

// Cadastra produto: somente administrador
router.post(
    '/',
    autenticar,
    autorizarPerfis('ADMINISTRADOR', 'ORGANIZADOR'),
    cadastrar
);

module.exports = router;
