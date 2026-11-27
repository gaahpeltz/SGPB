# SGPB — ajustes desta revisão

## Ajustes aplicados
- A autorização de rotas agora consulta o perfil ativo diretamente no PostgreSQL, evitando depender exclusivamente do perfil antigo contido no JWT.
- Removida a seleção e a prévia de fotos dos produtos na tela de gestão.
- Os formulários de início e fim das vendas dos lotes agora abrem calendários próprios.
- Removidas algumas mensagens técnicas visíveis ao usuário e substituída a indicação de pagamento sem informação por uma mensagem neutra.
- Mantida a paleta original vinho, vermelho, creme e branco.

## Ainda precisa ser implementado/validado
- Migrar as imagens dos eventos de Base64 no JSON para upload multipart com Multer e armazenamento em disco/servidor; nesta revisão o fluxo antigo de imagem do evento foi preservado para não quebrar cadastros existentes.
- Atualizar a tela do comprador para navegar por evento, depois lote e produtos, exibindo a foto do evento em cada evento. A tela atual ainda monta um catálogo agregado.
- Revisar visualmente as telas iniciais específicas de todos os perfis.
- Validar o fluxo de pagamento com um usuário ATENDENTE real e token recém-gerado.
- Compilar o Android no ambiente do usuário. A compilação não pôde ser executada aqui porque o Gradle Wrapper precisa baixar Gradle 8.7 e o ambiente não tem acesso à internet.

## Instruções
1. Faça backup do projeto atual.
2. Extraia este ZIP em uma pasta nova.
3. Copie o `.env` do backend original para `backend/.env` (não compartilhe esse arquivo).
4. Em `backend`, execute `npm install` e depois `npm start`.
5. Abra a pasta raiz no Android Studio e sincronize o Gradle.
6. Faça login novamente com o usuário ATENDENTE para gerar um token novo e testar a confirmação.
