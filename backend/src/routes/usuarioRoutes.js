
const express = require('express');
const router = express.Router();

const { cadastrar } = require('../controllers/usuarioController');

// POST /api/usuarios/cadastro
router.post('/cadastro', cadastrar);

module.exports = router;
