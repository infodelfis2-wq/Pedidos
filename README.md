# Tike Bar

App Android nativo (Kotlin) para venda de produtos com foto em bar/lanchonete,
tipo comanda/tique. 100% local — sem servidor, sem internet.

## Gerar o APK automaticamente (GitHub Actions)

O projeto já vem com `.github/workflows/main.yml`. Basta subir pra um
repositório no GitHub:

```bash
cd tikebar
git init
git add .
git commit -m "Tike Bar"
git branch -M main
git remote add origin https://github.com/SEU_USUARIO/tikebar.git
git push -u origin main
```

Depois disso:

1. No GitHub, vá na aba **Actions** do repositório.
2. O workflow **"Gerar APK"** roda sozinho a cada push (ou clique em
   **Run workflow** pra rodar na hora).
3. Quando terminar (uns 3-5 minutos), abra a execução e baixe o artefato
   **tikebar-debug-apk** — é o `.apk` pra instalar no celular.

Esse APK é de **debug** (não assinado para loja, mas instala e funciona
normalmente em qualquer aparelho, inclusive com PIX e impressão). Pra gerar
um APK de **release** assinado (pra distribuir de verdade), me avisa que eu
adiciono um segundo job no workflow usando um keystore guardado como GitHub
Secret.

## Como abrir

1. Abra o **Android Studio** (versão recente, com suporte a Kotlin 1.9 / AGP 8.5).
2. **File > Open** e selecione a pasta `tikebar/`.
3. Ao abrir, o Android Studio vai baixar sozinho o Gradle Wrapper (jar) e
   sincronizar as dependências (Room, Coil, ESCPOS-ThermalPrinter-Android via
   JitPack). É necessário estar com internet nessa primeira sincronização.
4. Rode em um celular/tablet Android real (emulador não tem Bluetooth físico
   para testar a impressora).

## Como funciona

- **Login**: ao abrir o app pela primeira vez, você cria o administrador
  (nome + PIN). Depois disso, cada pessoa que for usar o app (dono, garçom)
  tem seu próprio usuário com PIN. O aparelho fica logado entre uso
  (sessão salva), até alguém tocar em **Sair**.
- **Cadastro de Produtos** (menu ⋮ > Produtos, só admin): cadastra nome,
  preço, categoria, foto (câmera ou galeria) e se está ativo.
- **Tela principal**: lista comandas abertas. Toque em **+** pra abrir uma
  nova venda — informe a mesa/cliente, ou marque **"Sem mesa / retirada"**
  pra uma venda avulsa de balcão (o cliente escolhe, paga e recebe o tique
  pra retirar, sem precisar de mesa).
- **Tela da venda**: grid de produtos com foto — toque pra adicionar (pede
  quantidade). Lista de itens lançados e total à direita (com taxa de
  serviço somada automaticamente, se configurada e não for retirada).
  Botão **Fechar e imprimir** abre a escolha da forma de pagamento.
- **Forma de pagamento**: Dinheiro, Cartão (confirmação manual) ou **PIX**
  — usa o gateway definido como padrão em Configurações (Asaas ou Mercado
  Pago), gera QR code, confirma o pagamento automaticamente e só então
  imprime e fecha.
- **Configurações** (menu ⋮, só admin): chaves do Asaas e do Mercado Pago
  (cada uma guardada criptografada só no aparelho), qual dos dois é o
  gateway padrão, e o percentual da taxa de serviço.
- **Impressoras** (menu ⋮): pareie a impressora térmica Bluetooth (ESC/POS,
  58mm ou 80mm) antes, nas configurações do Android, depois selecione ela
  aqui e teste a impressão.
- **Histórico** (menu ⋮): comandas fechadas com total e forma de pagamento;
  vendas de retirada aparecem marcadas com 🥡.
- **Gerenciamento** (menu ⋮, só admin):
  - **Usuários e permissões**: cria/edita/inativa garçons e admins, define
    o PIN de cada um. Garçom só vende e fecha comanda; admin acessa tudo.
  - **Relatório de vendas**: totais de Hoje / 7 dias / 30 dias, separados
    por forma de pagamento e por atendente, mais o total de taxa de
    serviço arrecadada no período.

## Configurar os pagamentos PIX

1. Abra **Configurações** (logado como admin).
2. Escolha o **gateway padrão**: Asaas ou Mercado Pago.
3. Cole a chave de cada um que for usar:
   - **Asaas**: API Key do painel (Integrações > API). Marque "produção"
     se for a chave real.
   - **Mercado Pago**: Access Token (Suas integrações > credenciais).
     `TEST-...` é sandbox, `APP_USR-...` é produção — o app detecta sozinho.
4. Salve. Na hora de fechar uma venda, escolha "PIX" e o app usa o gateway
   marcado como padrão.

**Importante:** o pagamento PIX exige internet no momento de fechar a
venda. O resto do app (cadastro, comandas, impressão manual) continua
100% offline.

## Observações técnicas

- Banco local: Room/SQLite (`tikebar.db`), sem sincronização externa.
- Fotos ficam salvas em armazenamento interno do app
  (`getExternalFilesDir/fotos_produtos`) — não some ao desinstalar até
  limpar dados.
- Impressão: lib `DantSu/ESCPOS-ThermalPrinter-Android`, funciona com a
  maioria das impressoras térmicas Bluetooth genéricas do mercado (as
  mesmas usadas em iFood/PDV).
- Excluir um produto ou um usuário **não** apaga o histórico de vendas
  (nome/preço e nome do atendente ficam gravados no momento da venda).
- Chaves do Asaas e do Mercado Pago guardadas com `EncryptedSharedPreferences`
  (AES-256), nunca em texto puro ou no código-fonte. PINs de usuário são
  guardados como hash SHA-256, nunca em texto puro.
- **Atenção ao evoluir o banco**: o app está usando
  `fallbackToDestructiveMigration()` — bom enquanto não há dados reais em
  produção, mas antes de colocar em uso de verdade em algum bar/evento,
  troque por uma `Migration` real do Room pra não apagar o banco de um
  cliente numa atualização futura.

## Possíveis evoluções (não incluídas ainda)

- Editar quantidade de um item já lançado (hoje: remove e lança de novo).
- Categorias com abas/filtro no grid.
- Exportar/backup do banco (útil pra trocar de aparelho).
- Split de pagamento (dividir conta entre pessoas).
- Webhook do gateway em vez de polling (precisaria de um backend recebendo
  a notificação — hoje o app confia só na consulta periódica de status).
- Tela de troca rápida de usuário sem precisar sair completamente.


