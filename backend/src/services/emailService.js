
const nodemailer = require('nodemailer');

const transporter = nodemailer.createTransport({
    service: 'gmail',
    auth: {
        user: process.env.EMAIL_USER,
        pass: process.env.EMAIL_APP_PASSWORD
    }
});

async function verificarConexaoEmail() {
    try {
        await transporter.verify();
        console.log('Conexão com o Gmail estabelecida com sucesso!');
        return true;
    } catch (erro) {
        console.error('Erro na conexão com o Gmail:', erro.message);
        return false;
    }
}

async function enviarEmail({ para, assunto, texto, html }) {
    return await transporter.sendMail({
        from: `"SGPB - ABADEUS" <${process.env.EMAIL_USER}>`,
        to: para,
        subject: assunto,
        text: texto,
        html
    });
}

module.exports = {
    verificarConexaoEmail,
    enviarEmail
};
