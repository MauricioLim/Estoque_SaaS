# Roteiro manual (para o QA)

DevTools em 360px, API no ar, e-mails `@exemplo.test`. Escrito pelo dev-frontend na T5; a T6 acrescenta a tela de usuários.

## T5: criar conta, login, início e sair
1. **CA4:** em /criar-conta, nome da empresa vazio e senha `abc1234`. Aparecem erros ao lado dos dois campos, e a aba Network não mostra requisição.
2. **CA37:** em /criar-conta, tudo certo menos a senha `abc1234`. Breakpoint na linha `setErros(locais)` de `src/telas/CriarConta.tsx`; ao parar, rode `locais = {}` no console. O 400 da API aparece ao lado da senha. Alternativa: Local Overrides.
3. **CA1:** crie uma conta válida. Você cai em / com o nome da empresa e o seu.
4. **CA11:** como DONO, aparecem "Usuários" e "Sair".
5. **CA2:** feche e reabra o navegador. Você cai em / sem digitar a senha.
6. **CA14:** logado, digite /login e /criar-conta na barra. Os dois levam a /.
7. **CA9:** "Sair" leva a /login, e reabrir o site também leva ao login.
8. **CA10:** depois de sair, botão voltar e /usuarios continuam no login, sem nome nem empresa à vista.
9. **CA3:** outra conta com o mesmo e-mail, em MAIÚSCULAS e com espaços nas pontas: "E-mail já cadastrado" com o link "Entrar", os outros campos preenchidos e nenhuma empresa nova.
10. **CA5:** rede em "Slow 3G", dois toques rápidos em "Criar conta": um só POST, você cai em / e não aparece "E-mail já cadastrado".
11. **CA8:** login com o e-mail vazio mostra "Informe o e-mail" ao lado do campo e nada é enviado.
12. **CA7:** senha errada, e-mail inexistente e usuário desativado mostram "E-mail ou senha inválidos" no topo, com os campos preenchidos.
13. **CA6 e CA12:** entre como funcionário em outro navegador: empresa certa, o nome dele e "Sair", sem "Usuários".
14. **CA13:** logado em /, DevTools Offline e recarregue: "Sem conexão..." com "Tentar de novo". Online de novo e "Tentar de novo": volta a / sem logar.
15. **CA15:** no Application, troque `validade.token` por um token inválido e recarregue: login com "Sua sessão terminou. Entre novamente.".
16. **CA16:** desative o funcionário. No navegador dele, recarregue ou volte ao Início: login com o mesmo aviso; entrar de novo dá "E-mail ou senha inválidos".
17. **CA40:** em 360px, /login, /criar-conta (com todos os erros e "Mostrar" na senha), / e o login com aviso: sem rolagem horizontal, inclusive com nome de empresa enorme sem espaços.
18. **CA43:** em todo o roteiro, nenhum erro de CORS no console.
19. **Teclado:** Tab percorre campos, "Mostrar" e o botão; Enter envia; o foco vai ao primeiro campo com erro; no celular, o e-mail abre o teclado de e-mail sem maiúscula.

## T6: usuários
Preparação: duas contas criadas pelo /criar-conta, cada uma num navegador (ou perfil) diferente:
- **Empresa A:** dono `dono.a@exemplo.test`.
- **Empresa B:** dono `dono.b@exemplo.test`, com um funcionário `func.b@exemplo.test`.

1. **CA19:** com o dono A recém-criado, toque em "Usuários". A lista mostra só o dono (Dono, Ativo), **sem** botão "Desativar", com "Você ainda não cadastrou funcionários" e o botão "Cadastrar funcionário".
2. **Novo usuário, validação local:** em "Cadastrar funcionário", envie tudo vazio. Aparecem "Informe o nome", "Informe o e-mail" e "Informe a senha" ao lado dos campos, o foco vai para o Nome e a aba Network não mostra requisição. Repita com e-mail `x` e senha `abc1234`: "E-mail inválido" e "A senha deve ter de 8 a 72 caracteres".
3. **CA23:** cadastre `func.a@exemplo.test` com senha `senha1234`. Você volta para /usuarios com "Funcionário cadastrado. Passe o e-mail e a senha para ele.", e ele aparece como Funcionário, Ativo. A senha não aparece em lugar nenhum.
4. **Aviso não volta:** com o aviso na tela, recarregue a página (F5). A lista aparece **sem** o aviso. Volte ao início e entre em "Usuários" de novo: também sem o aviso.
5. **CA24:** em outro navegador, entre como `func.a@exemplo.test`. Aparece a empresa A, o nome dele e "Sair", sem "Usuários".
6. **CA20:** no navegador do funcionário, digite /usuarios e depois /usuarios/novo na barra. As duas mostram "Você não tem permissão para acessar esta tela" e "Voltar para o início", sem nenhum nome ou e-mail. A aba Network não mostra GET /api/usuarios. Ele continua logado ao voltar ao início.
7. **CA25:** como dono A, cadastre outro funcionário com `FUNC.A@exemplo.test ` (maiúsculas e espaço no fim). Aparece "E-mail já cadastrado" ao lado do e-mail, nome e senha continuam preenchidos, e a lista não ganha ninguém.
8. **CA26:** Network em "Slow 3G", preencha um funcionário novo (`func2.a@exemplo.test`) e toque duas vezes rápido em "Cadastrar". Um só POST /api/usuarios, você volta à lista com o aviso, e não aparece "E-mail já cadastrado".
9. **CA27:** Network em "Offline", tente cadastrar `func3.a@exemplo.test`. Aparece "Sem conexão. Verifique a internet e tente de novo." no topo, os dados continuam no formulário. Volte para "No throttling" e **não** toque em nada: a lista (abra em outra aba) não tem `func3.a`. Só ao tocar em "Cadastrar" de novo o funcionário é criado.
10. **CA28 e CA30:** na lista, toque em "Desativar" do `func.a`. Antes de qualquer requisição, abre a confirmação "Desativar {nome}? Essa pessoa não vai mais conseguir entrar no sistema. Você pode reativar depois.". Cancele: a aba Network não mostra POST, e ele continua Ativo.
11. **CA29:** de novo "Desativar" do `func.a`, agora confirme. Ele aparece como Inativo, com o botão "Reativar". No outro navegador, tente entrar como `func.a`: "E-mail ou senha inválidos".
12. **CA31:** toque em "Reativar" do `func.a`. Não há confirmação, e ele volta a Ativo. Ele entra com `senha1234`.
13. **CA32:** Network em "Slow 3G". Dois toques rápidos em "Reativar" de um inativo (ou em "Desativar", confirmando): um só POST `/reativar` (ou `/desativar`), os botões ficam desabilitados durante o envio, aparece "Reativando..." (ou "Desativando...") e, ao final, a lista mostra a situação certa. Depois do POST vem um GET /api/usuarios.
14. **CA18:** com o dono A, o `func.a` ativo e o `func2.a` desativado, a lista mostra os 3 com nome, e-mail, papel (Dono/Funcionário) e situação (Ativo/Inativo) corretos, na ordem da API.
15. **CA21:** no navegador do dono B, abra /usuarios. Aparecem só o dono B e `func.b`; nenhum usuário da empresa A. No navegador do dono A, nenhum usuário da empresa B. Confira também a resposta do GET na aba Network.
16. **CA22:** como dono A, cadastre um funcionário com o nome `<b>Ana</b><script>alert(1)</script>` e e-mail `ana.a@exemplo.test`. Na lista, o nome aparece **exatamente** como digitado, com os sinais `<` e `>` visíveis, sem negrito e sem nenhum alerta. Toque em "Desativar" dele: a confirmação mostra o mesmo texto puro.
17. **409 do dono (RN13):** na tela o dono não tem botão "Desativar". Para conferir a regra na API, use o Swagger com o token do dono A (copie `validade.token` do Application) e chame `POST /api/usuarios/{id do dono}/desativar`: 409 "O dono da empresa não pode ser desativado". Para ver a mensagem na tela, use Local Overrides para trocar a resposta de um `POST .../desativar` por 409 com esse `detail`: o texto aparece no topo da lista, e a lista é recarregada.
18. **403 vindo da API (RN10):** nesta entrega não há como trocar o papel de um usuário. Como dono A, use Local Overrides para trocar a resposta de GET /api/usuarios por status 403 e recarregue: aparece "Você não tem permissão para acessar esta tela", sem dados, e a sessão continua.
19. **Sem conexão na lista:** em /usuarios, Network "Offline" e recarregue a página: "Sem conexão..." com "Tentar de novo" e "Sair". Online e "Tentar de novo": a lista volta sem pedir login. Com a lista aberta, "Offline" e toque em "Desativar" (confirmando) de um funcionário: "Sem conexão..." no topo, e ele continua como estava.
20. **Sair sem conexão (ajuste da T6 no Início):** logado, Network "Offline" e recarregue /: aparece "Sem conexão..." com "Tentar de novo" e "Sair". Toque em "Sair": vai para /login, e o `validade.token` some do Application. Faça o mesmo voltando ao início pelo link (com o app já carregado e a rede em "Offline"): o "Sair" também aparece.
21. **CA40:** em 360px, /usuarios (com o nome do CA22, um e-mail longo sem espaços como `nome.muito.longo.sem.espaco.nenhum.aqui@exemplo.test` e o aviso de sucesso) e /usuarios/novo (com todos os erros e "Mostrar" na senha): sem rolagem horizontal, botões com pelo menos 44px.
22. **CA43:** em todo o roteiro, nenhum erro de CORS no console (GET, POST e o preflight dos POST de desativar e reativar).
23. **Teclado e leitor de tela:** Tab percorre "Voltar para o início", "Cadastrar funcionário" e os botões de cada cartão; o nome acessível dos botões é "Desativar {nome}" e "Reativar {nome}"; o aviso de sucesso é anunciado (role="status") e o de erro também (role="alert").
