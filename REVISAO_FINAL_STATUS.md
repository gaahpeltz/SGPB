# SGPB — revisão consolidada

## Alteração implementada nesta revisão
- Catálogo do comprador reorganizado em três níveis: Eventos → Lotes do evento → Produtos do lote.
- Ao selecionar um produto, o fluxo existente de detalhe, quantidade e checkout é reutilizado.
- A imagem do evento (quando cadastrada no campo `imagem_url`) é exibida no cartão do evento. Não foram adicionadas fotos aos produtos.
- A navegação de volta respeita o nível anterior do catálogo.

## Mantido do ZIP-base
- Telas Início personalizadas que já estavam no projeto-base.
- Paleta vinho, vermelho, creme e branco.
- Calendários do formulário de lotes.
- Remoção da seleção de imagens dos produtos.
- Middleware de autorização que consulta o perfil ativo no banco; as rotas de pagamentos incluem ADMINISTRADOR e ATENDENTE.

## Ainda precisa de validação/continuação
- A confirmação de pagamento do ATENDENTE depende de teste com conta ATENDENTE ativa e novo login/token no ambiente PostgreSQL real. O código de rota permite o perfil, mas não foi possível reproduzir o erro 403 sem acesso ao banco e à conta de teste.
- A modernização visual global e a limpeza de todos os textos técnicos ainda não foram concluídas integralmente.
- Upload multipart/Multer para fotos de eventos não foi migrado nesta revisão; o fluxo de imagem existente foi mantido para não quebrar cadastros já feitos.
- Compilação Android não validada neste ambiente: o Gradle Wrapper tentou baixar Gradle 8.7 e a conexão com `services.gradle.org` não estava disponível.

## Testes executados
- `node --check` em `authMiddleware.js` e `pagamentoController.js`: sem erros de sintaxe.
- Gradle: não executou, pois não conseguiu baixar a distribuição 8.7.

## Instalação
1. Faça backup do projeto atual.
2. Extraia o ZIP em uma pasta nova.
3. Copie o `.env` do backend antigo para `backend/.env` sem compartilhar esse arquivo.
4. Execute `npm install` na pasta `backend`.
5. Abra a raiz do projeto no Android Studio, sincronize o Gradle e faça Rebuild.
6. Teste o catálogo e os perfis. Para o Atendente, saia da conta e entre novamente para gerar token atualizado.
