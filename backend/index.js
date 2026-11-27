
const express = require('express');
const cors = require('cors');
const pool = require('./src/config/database');
const app = express();

const authRoutes = require('./src/routes/authRoutes');
const usuarioRoutes = require('./src/routes/usuarioRoutes');
const eventoRoutes = require('./src/routes/eventoRoutes');
const produtoRoutes = require('./src/routes/produtoRoutes');
const loteRoutes = require('./src/routes/loteRoutes');
const loteProdutoRoutes = require('./src/routes/loteProdutoRoutes');
const pedidoRoutes = require('./src/routes/pedidoRoutes');
const pagamentoRoutes = require('./src/routes/pagamentoRoutes');
const retiradaRoutes = require('./src/routes/retiradaRoutes');

app.use(cors());
app.use(express.json({ limit: '6mb' }));

app.use('/api/auth', authRoutes);
app.use('/api/usuarios', usuarioRoutes);
app.use('/api/eventos', eventoRoutes);
app.use('/api/produtos', produtoRoutes);
app.use('/api/lotes', loteRoutes);
app.use('/api/lote-produtos', loteProdutoRoutes);
app.use('/api/pedidos', pedidoRoutes);
app.use('/api/pagamentos', pagamentoRoutes);
app.use('/api/retiradas', retiradaRoutes);

// Rota inicial
app.get('/', (req, res) => {
    res.json({
        mensagem: 'API SGPB funcionando!',
        sistema: 'Sistema de Gestão da Paella Beneficente'
    });
});

// Teste de conexão com o banco
app.get('/api/health', async (req, res) => {
    try {
        const resultado = await pool.query(`
            SELECT
                current_database() AS banco,
                current_schema() AS schema,
                COUNT(*) AS total_tabelas
            FROM information_schema.tables
            WHERE table_schema = 'app'
            AND table_type = 'BASE TABLE'
        `);

        res.json({
            status: 'OK',
            mensagem: 'API conectada ao PostgreSQL!',
            banco: resultado.rows[0].banco,
            schema: resultado.rows[0].schema,
            total_tabelas: Number(resultado.rows[0].total_tabelas)
        });

    } catch (erro) {
        console.error('Erro ao consultar banco:', erro.message);

        res.status(500).json({
            status: 'ERRO',
            mensagem: 'Não foi possível conectar ao banco de dados.'
        });
    }
});


const PORTA = process.env.PORT || 3000;

app.listen(PORTA, '0.0.0.0', () => {
    console.log(`Servidor SGPB rodando na porta ${PORTA}`);
});