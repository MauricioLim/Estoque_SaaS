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
