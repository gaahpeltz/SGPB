# SGPB — Sistema de Gestão da Paella Beneficente

Projeto Android (Kotlin + Jetpack Compose) integrado a uma API Node.js/Express e PostgreSQL.

## Funcionalidades mantidas
- Autenticação por perfil.
- Gestão de eventos, lotes e produtos.
- Catálogo do comprador e criação de pedidos.
- Consulta de pedidos.
- Gestão e confirmação de retiradas pelo perfil Responsável pela Retirada.

## Ajustes desta versão
- Paleta original preservada: vinho, vermelho, creme, grafite e verde de confirmação.
- Padronização de formas e superfícies Material 3 para dar acabamento consistente às telas.
- Perfil ATENDENTE com acesso exclusivo à gestão de pagamentos.
- Administrador também pode consultar e atualizar pagamentos.
- Seleção de fotos da galeria para eventos e produtos. As imagens são reduzidas no Android e armazenadas no campo `imagem_url` do PostgreSQL como Data URL Base64; o backend aceita JSON de até 6 MB.
- Fotos de eventos e produtos aparecem nas respectivas telas e no catálogo do comprador.

## Backend
Na pasta `backend`:

1. Copie `.env.example` para `.env`.
2. Preencha as credenciais do PostgreSQL, o segredo JWT e as credenciais de e-mail, se usar recuperação de senha.
3. Execute `npm install`.
4. Execute `npm start`.

Não publique o arquivo `.env` nem compartilhe credenciais.

## Android
Abra a pasta `SGPB` no Android Studio, confira o endereço da API em `ApiConfig.kt` e sincronize o Gradle. Depois execute o app em um emulador ou dispositivo conectado à mesma rede do backend.

## Observações
- A confirmação de pagamento continua sendo demonstrativa/manual; não existe integração com adquirente ou banco.
- A compilação Android deve ser validada no Android Studio do projeto, pois este ambiente de revisão não conseguiu baixar a distribuição Gradle 8.7 por falta de conexão externa.
