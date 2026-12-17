# Spec: Frontend base (site responsivo, conta, login e usuários)

**Status:** aprovada pelo dono em 2026-12-17.

## Problema
O produto só existe como API, e o dono da loja não consegue usá-lo sem o Swagger. Esta entrega é o primeiro contato visual dele com o sistema, quase sempre pelo celular, no balcão. Ele precisa:
- criar a conta;
- entrar e ver que está na empresa certa;
- dar acesso aos funcionários sem passar a própria senha;
- cortar o acesso de quem saiu.

Esta entrega cria a base em que as próximas telas vão entrar: sessão, navegação, tratamento de erros e um atalho com ícone na tela inicial do celular.

**Decisão do dono (2026-12-17):** é um **site responsivo**, não um app separado. Ele tem só um manifest (nome e ícone) para permitir "Adicionar à tela inicial". **Não há service worker** nesta entrega: o modo offline e a atualização automática da versão instalada ficam para depois do MVP, só se os pilotos pedirem.

Para isso, a API precisa de dois ajustes:
- o erro 400 de validação hoje diz só "Invalid request content.", sem indicar o campo;
- a API não aceita chamadas de um front hospedado em outro endereço (CORS).

## Quem usa
- **DONO:** cria a conta da empresa, entra, gerencia os funcionários e sai.
- **FUNCIONARIO:** entra com o e-mail e a senha inicial que o dono passou, vê a tela inicial e sai. Não gerencia usuários.
- **Pessoa sem conta:** cria a conta da empresa.

## Histórias
- H1: Como pessoa sem conta, quero criar a conta da minha empresa e o meu acesso de dono pelo celular, para começar a usar sem depender de ninguém.
- H2: Como DONO ou FUNCIONARIO, quero entrar com e-mail e senha, para usar o sistema da minha empresa.
- H3: Como usuário logado, quero sair, para que quem pegar o aparelho depois não use o meu acesso.
- H4: Como usuário logado, quero abrir o app e cair direto na tela inicial com o nome da minha empresa.
- H5: Como usuário, quero ser levado ao login com uma mensagem clara quando a minha sessão acabar.
- H6: Como DONO, quero ver os usuários da minha empresa e a situação de cada um.
- H7: Como DONO, quero cadastrar um funcionário com nome, e-mail e senha inicial.
- H8: Como DONO, quero desativar um funcionário (com confirmação) e reativá-lo depois.
- H9: Como usuário, quero ver o erro ao lado do campo que preenchi errado, em português.
- H10: Como dono da loja, quero pôr um atalho do sistema, com ícone próprio, na tela inicial do celular.
- H11: Como dono do produto, quero que a API só aceite chamadas de navegador vindas do endereço do nosso front, configurável sem mexer no código.

## Regras de negócio

**Sessão**
- RN1: Ao criar a conta ou entrar, a sessão fica guardada **neste aparelho e neste navegador**. Fechar e reabrir o app, ou reiniciar o celular, não pede login de novo enquanto a sessão valer (8h, a validade do token). A sessão nunca vai na URL e não aparece na tela.
- RN2: **Sair** apaga a sessão do aparelho e volta para o login. Depois disso, o botão "voltar" não mostra telas nem dados do usuário anterior. Sair não encerra o acesso no servidor, porque não há revogação de token (ADR 0002).
- RN3: Qualquer 401 da API com o usuário logado, com corpo vazio ou com mensagem, encerra a sessão como em RN2 e leva ao login com o aviso "Sua sessão terminou. Entre novamente.". **Exceção:** o 401 da própria tela de login mostra "E-mail ou senha inválidos" e nada mais.
- RN4: Ao abrir o app com sessão guardada, ele consulta `/api/me` e mostra a tela inicial.
  - Se a resposta for 401, vale RN3.
  - Sem internet, mostra o aviso de sem conexão com a opção de tentar de novo, e **não** encerra a sessão.
  - Sem sessão guardada, abre no login.
- RN5: Navegação:
  - logado, as telas de login e de criar conta levam à tela inicial;
  - sem login, qualquer tela interna leva ao login;
  - endereço inexistente leva à tela inicial (com login) ou ao login (sem login).
- RN6: O app consulta `/api/me` ao abrir e sempre que entra na tela inicial. Assim, um funcionário desativado sai na próxima vez que fizer uma dessas ações (ADR 0004).
- RN7: Depois de entrar de novo por causa da RN3, o usuário vai para a tela inicial.

**Tela inicial e navegação**
- RN8: A tela inicial mostra o nome da empresa, o nome do usuário e "Sair". Para o DONO, mostra também o acesso a "Usuários".
- RN9: O que aparece segue o papel devolvido por `/api/me`. Esconder um botão é só conveniência: a proteção real é o 403 da API (ADR 0004).
- RN10: Se o FUNCIONARIO abrir a tela de usuários pelo endereço, ou se a API responder 403, o app mostra "Você não tem permissão para acessar esta tela" e um atalho para a tela inicial. Não mostra dados e não encerra a sessão.

**Usuários (só DONO)**
- RN11: A lista mostra nome, e-mail, papel (Dono ou Funcionário) e situação (Ativo ou Inativo), na ordem da API. Os inativos continuam na lista.
- RN12: Quando a lista tem só o dono, aparece o texto "Você ainda não cadastrou funcionários" e o botão de cadastrar.
- RN13: A linha do DONO não tem botão de desativar. Se a API responder 409, o app mostra a mensagem dela.
- RN14: Desativar pede confirmação, com o nome da pessoa e o aviso de que ela não vai mais conseguir entrar. Cancelar não envia nada. Reativar não pede confirmação.
- RN15: Depois de criar, desativar ou reativar, a lista se atualiza sem recarregar a página. Ao criar, aparece "Funcionário cadastrado. Passe o e-mail e a senha para ele.". A senha não aparece de novo.
- RN16: E-mail em uso aparece ao lado do campo e-mail como "E-mail já cadastrado". Na criação de conta, vem com atalho para entrar. Todo 409 dessas duas ações é tratado assim, inclusive o que chega como "Conflito com dados existentes".

**Formulários e erros**
- RN17: O app confere antes de enviar as mesmas regras da API:
  - nome da empresa e nome obrigatórios, até 150 caracteres;
  - e-mail obrigatório e válido, até 254;
  - senha de 8 a 72 caracteres.

  A API continua sendo quem decide.
- RN18: Os erros 400 da API aparecem ao lado de cada campo indicado. Um erro que não é de nenhum campo aparece no topo do formulário.
- RN19: Ao enviar um formulário ou uma ação, o botão fica bloqueado e mostra que está enviando. Tocar duas vezes gera **um** envio.
- RN20: Em caso de erro, os dados digitados continuam no formulário.
- RN21: Sem internet ou com a API fora do ar, o app mostra "Sem conexão. Verifique a internet e tente de novo.". Ele não guarda o pedido para enviar depois, não encerra a sessão e não mostra dados antigos como se fossem atuais.
- RN22: Erro inesperado (500 ou resposta incompreensível) mostra "Não foi possível concluir. Tente de novo.", sem detalhes técnicos.
- RN23: Os campos de senha têm a opção de mostrar o texto. O campo de e-mail abre o teclado de e-mail, sem maiúscula automática. O navegador pode oferecer salvar a senha.
- RN24: Nomes e e-mails aparecem sempre como texto puro, sem interpretar código ou marcação.
- RN25: Todos os textos estão em português do Brasil.

**Celular e atalho na tela inicial**
- RN26: O layout é pensado para celular. Em telas a partir de 360 px, não há rolagem horizontal e os botões são fáceis de tocar. No computador também funciona.
- RN27: **O site tem um manifest** com nome e ícone próprios. Com ele, a opção "Adicionar à tela inicial" do navegador cria um atalho com esse ícone, que abre o site em tela cheia, sem a barra do navegador.
- RN28: **O site não tem service worker.** Por isso:
  - não funciona offline: sem internet, quando o site já está aberto, só aparece o aviso da RN21;
  - não guarda respostas da API nem arquivos do site no aparelho;
  - não envia notificações.

  Toda versão nova publicada aparece na próxima abertura, como em qualquer site.
- RN29: O README explica como pôr o atalho na tela inicial e como abrir o site no celular pela rede local.

**API**
- RN30: Todo 400 de validação lista cada campo inválido pelo nome usado no envio (`nomeEmpresa`, `nome`, `email`, `senha`), com mensagem em português que qualquer pessoa entende. Exemplos: "Informe o nome da empresa", "E-mail inválido", "A senha deve ter de 8 a 72 caracteres". O texto geral do erro também fica em português.
- RN31: Mensagens em português são obrigatórias e testadas em criar conta, entrar e criar funcionário. Em produto e fornecedor, o 400 já lista os campos, mas a revisão dos textos fica para a Entrega 3.
- RN32: A resposta de erro nunca repete o valor enviado. Em especial, nunca repete a senha.
- RN33: Corpo malformado ou vazio responde 400 com mensagem geral em português, sem lista de campos e sem detalhes técnicos.
- RN34: CORS:
  - a API só aceita chamadas de navegador vindas das origens configuradas numa variável de ambiente;
  - nunca libera qualquer origem;
  - sem a variável, vale a origem local de desenvolvimento documentada no README.
- RN35: As regras de papel e de isolamento da Entrega 1 não mudam.

**Documentação**
- RN36: O README na raiz explica, em português:
  - o que instalar;
  - como subir o banco, a API e o front em desenvolvimento;
  - como gerar o build do front;
  - as variáveis de ambiente;
  - como abrir o app no celular na mesma rede;
  - como pôr o atalho na tela inicial do celular.

## Critérios de aceite

**H1: criar conta**
- CA1: Dado que não há login, quando a pessoa preenche os dados válidos e envia, então cai na tela inicial logada, com o nome da empresa e o dela.
- CA2: Depois do CA1, quando ela fecha e reabre o navegador ou o app, então cai na tela inicial sem digitar a senha.
- CA3 (erro): Quando a pessoa cria conta com um e-mail já usado, mesmo com maiúsculas ou espaços nas pontas, então aparece "E-mail já cadastrado" ao lado do campo e-mail, com atalho para entrar, e nenhuma empresa é criada.
- CA4 (erro): Quando a pessoa envia com o nome da empresa vazio e uma senha de 7 caracteres, então aparece um erro ao lado de cada campo e nada é enviado à API.
- CA5 (erro): Quando a pessoa toca duas vezes seguidas em "Criar conta", então só uma requisição chega à API, ela cai na tela inicial e **não** aparece "E-mail já cadastrado".

**H2: entrar**
- CA6: Quando um DONO e um FUNCIONARIO ativos entram com os dados corretos, então cada um cai na tela inicial com o nome da própria empresa.
- CA7 (erro): Quando alguém entra com senha errada, com e-mail inexistente ou como usuário desativado, então aparece "E-mail ou senha inválidos", os campos continuam preenchidos e a pessoa continua no login.
- CA8 (erro): Quando alguém tenta entrar com o e-mail vazio, então aparece um erro ao lado do campo e nada é enviado.

**H3: sair**
- CA9: Quando o usuário toca em "Sair", então vai para o login, e reabrir o app também leva ao login.
- CA10 (erro): Depois de sair, o botão "voltar" e o endereço digitado da tela de usuários mantêm o usuário no login, sem mostrar dados do usuário anterior.

**H4: abrir já logado**
- CA11: O DONO logado vê o nome da empresa, o nome dele, "Usuários" e "Sair".
- CA12: O FUNCIONARIO logado vê o nome da empresa, o nome dele e "Sair", sem "Usuários".
- CA13 (erro): Logado e sem internet, o usuário vê o aviso de sem conexão com a opção de tentar de novo. Quando a internet volta e ele tenta de novo, cai na tela inicial sem precisar entrar de novo.
- CA14: Logado, ao abrir o endereço da tela de login ou de criar conta, o usuário é levado à tela inicial.

**H5: sessão encerrada**
- CA15 (erro): Com o token vencido, qualquer ação que chama a API leva ao login com "Sua sessão terminou. Entre novamente.".
- CA16 (erro): Um funcionário desativado pelo DONO, ao abrir o app ou voltar à tela inicial, vai para o login com o mesmo aviso e não consegue entrar de novo.
- CA17: O CA15 vale para 401 com corpo vazio e para 401 com mensagem. Os dois foram testados.

**H6: lista de usuários**
- CA18: Com o DONO, um funcionário ativo e um inativo, a lista mostra os 3 com nome, e-mail, papel e situação corretos.
- CA19: Numa empresa nova, a lista mostra só o DONO, sem botão de desativar, com "Você ainda não cadastrou funcionários" e o botão de cadastrar.
- CA20 (erro): Quando o FUNCIONARIO digita o endereço da tela de usuários, então vê "Você não tem permissão para acessar esta tela" e um atalho, nenhum dado de usuário aparece e ele continua logado.
- CA21: Usuários de outra empresa nunca aparecem na lista. Teste com duas empresas.
- CA22 (erro): Um funcionário com o nome `<b>Ana</b><script>alert(1)</script>` aparece na lista exatamente como foi digitado, e nenhum alerta abre.

**H7: cadastrar funcionário**
- CA23: Quando o DONO cadastra um funcionário com dados válidos, então volta para a lista com ele como Ativo e vê o aviso de cadastro.
- CA24: Depois do CA23, o funcionário entra em outro navegador e vê a tela inicial da mesma empresa, sem "Usuários".
- CA25 (erro): Quando o DONO cadastra com um e-mail já usado, então aparece "E-mail já cadastrado" ao lado do campo, os dados continuam no formulário e a lista não muda.
- CA26 (erro): Quando o DONO toca duas vezes em "Cadastrar", então só um funcionário é criado e não aparece erro de e-mail duplicado.
- CA27 (erro): Sem internet, o cadastro mostra o aviso de sem conexão, os dados continuam no formulário, nada é criado e nada é enviado sem o DONO tocar de novo.

**H8: desativar e reativar**
- CA28: Ao tocar em "Desativar", aparece uma confirmação com o nome do funcionário antes de qualquer envio.
- CA29: Ao confirmar, o funcionário aparece como Inativo, e o login dele falha com "E-mail ou senha inválidos".
- CA30 (erro): Ao cancelar, nada é enviado e o funcionário continua Ativo.
- CA31: "Reativar" volta o funcionário a Ativo sem confirmação, e ele entra com a senha que já tinha.
- CA32 (erro): Tocar duas vezes em "Desativar" ou "Reativar" gera um só envio, e a lista mostra a situação certa.

**H9: erros de validação**
- CA33: Na API, criar conta com `nomeEmpresa` vazio, `email` inválido e `senha` de 7 caracteres dá 400 com esses três campos listados, cada um com mensagem em português.
- CA34: Na API, criar funcionário e entrar com campos inválidos dá 400 com cada campo listado em português.
- CA35 (erro): Nenhuma resposta 400 contém o valor do campo `senha`. Teste com senha de 7 caracteres e com senha acima de 72 bytes.
- CA36 (erro): Corpo malformado ou vazio dá 400 com mensagem geral em português, sem detalhes técnicos.
- CA37: Com a validação do app contornada, os erros 400 da API aparecem ao lado de cada campo na tela.
- CA38: Os testes automatizados que já existem na API continuam passando.

**H10: atalho na tela inicial**
- CA39: Num Android com Chrome, "Adicionar à tela inicial" cria um atalho com o nome e o ícone definidos, e o atalho abre o site em tela cheia.
- CA40: Numa largura de 360 px, nenhuma tela tem rolagem horizontal.
- ~~CA41~~ e ~~CA42~~: removidos por decisão do dono (sem service worker). Os números não são reaproveitados.

**H11: CORS e documentação**
- CA43: Com a origem configurada, o front cria conta, entra e lista usuários sem erro de CORS.
- CA44 (erro): Uma origem não configurada é recusada, e a resposta nunca autoriza qualquer origem. Há teste automatizado.
- CA45: Sem a variável definida, a origem local documentada funciona.
- CA46: Seguindo só o README, numa máquina sem nada rodando, uma pessoa sobe o banco, a API e o front, gera o build sem erro e abre o app no celular na mesma rede.

## Permissões
| Ação | DONO | FUNCIONARIO | Sem login |
|---|---|---|---|
| Criar conta | vai à tela inicial | vai à tela inicial | sim |
| Entrar | sim | sim | sim |
| Sair | sim | sim | não se aplica |
| Tela inicial | sim | sim | vai ao login |
| Ver acesso a "Usuários" | sim | não | não |
| Tela de usuários | sim | sem permissão (API: 403) | vai ao login |
| Cadastrar funcionário | sim (sempre FUNCIONARIO) | 403 | 401 |
| Desativar | sim, exceto o DONO | 403 | 401 |
| Reativar | sim | 403 | 401 |
| Excluir usuário | ninguém | ninguém | ninguém |

## Dados pessoais
Nenhum dado novo. O aparelho guarda só a sessão, com o id do usuário, o id da empresa e o papel, sem nome, e-mail ou senha. A lista de usuários e os dados da empresa não ficam guardados no aparelho. Salvar a senha no gerenciador do navegador é escolha do usuário.

## Fora do escopo
- Telas de produto e fornecedor (Entrega 3).
- Troca e redefinição de senha, troca obrigatória e limite de tentativas (Entrega 2a).
- Recuperação de senha por e-mail.
- Service worker, offline, fila de envio, notificações push, atualização automática de versão instalada.
- Revogar o token no servidor.
- Voltar para a tela anterior depois de entrar de novo.
- Editar usuário ou empresa; busca, filtro e paginação de usuários.
- Termos de uso e política de privacidade (Entrega 11).
- Deploy, HTTPS de produção e build de produção da API (Entrega 11).
- Testes de ponta a ponta no navegador.
- Tema escuro, outros idiomas, identidade visual definitiva.
- Revisão dos textos de erro de produto e fornecedor (Entrega 3).

## Decisões do dono (2026-12-17)
1. O atalho se chama **"Validade"**, com um ícone simples provisório. Ambos podem ser trocados sem nova entrega.
2. A sessão de 8h fica como está e será reavaliada na Entrega 5.
3. A senha não é pedida duas vezes; há a opção de mostrar a senha (RN23).
4. A variável de CORS aceita uma lista de origens. Em produção, só o endereço oficial.
5. Depois de 20 segundos sem resposta, a situação é tratada como sem conexão (RN21). O valor é uma estimativa a ajustar.
6. Os testes automatizados do front cobrem só a regra de sessão (401) e a exibição dos erros por campo. O resto fica com o QA manual.
7. A tela de usuários (H6 a H8) fica nesta entrega.
8. É um site responsivo com manifest e sem service worker (ver Problema).

## Notas para quem implementar (não fazem parte da spec)
- Mensagens que já existem: "E-mail ou senha inválidos", "Sessão inválida. Faça login novamente." e "O dono da empresa não pode ser desativado".
- Não há CORS no `SecurityConfig`. O 400 genérico vem da classe base herdada pelo `ApiExceptionHandler`.
- A API conta os 150 caracteres do nome antes de aparar os espaços. O front deve contar igual, para não aceitar o que a API recusa.
