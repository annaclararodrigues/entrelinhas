# Regras de Negócio

Numeração contínua em todo o projeto (não reinicia por módulo). Uma regra que muda não perde o número: é editada, com a data da alteração. Uma regra que deixa de valer fica riscada, com o motivo.

Testes de regra de negócio citam o número no nome, ex.: `deveImpedirVotoNaPropriaLigacao_RN18()`.

## Autenticação (Módulo 1)

| RN | Regra | Issue |
| --- | --- | --- |
| RN01 | O nome do leitor é obrigatório e tem de 2 a 100 caracteres, sem contar espaços nas pontas. | #19 |
| RN02 | O e-mail é obrigatório, tem formato válido e é guardado normalizado: em minúsculas e sem espaços nas pontas. | #19 |
| RN03 | O e-mail é único. Um cadastro com e-mail já usado (depois de normalizado) é recusado com "Este e-mail já está cadastrado". | #19 |
| RN04 | A senha tem de 15 a 64 caracteres (cada caractere Unicode conta como um, depois da normalização NFC) e no máximo 72 bytes, sem exigência de letras maiúsculas, números ou símbolos. Só o hash da senha é guardado. | #19 |
| RN05 | Quem se cadastra já entra logado: o cadastro devolve a sessão, como o login. | #19 |
| RN06 | Login com e-mail inexistente ou senha errada recebe a mesma mensagem, "E-mail ou senha inválidos", para não revelar quais e-mails têm conta. | #19 |
| RN07 | A sessão usa dois tokens: um token de acesso, válido por 1 hora, e um token de renovação, válido por 7 dias. Cada renovação dá mais 7 dias: quem usa o app pelo menos uma vez por semana não precisa entrar de novo. | #20 |
| RN08 | Cada token de renovação só pode ser usado uma vez: ao renovar, ele é invalidado e um novo é emitido na mesma família (os tokens nascidos do mesmo login). | #20 |
| RN09 | Se um token de renovação já usado for apresentado de novo, todos os tokens da família dele são invalidados, e o leitor precisa entrar de novo naquele dispositivo. As sessões de outros dispositivos continuam valendo. Exceção: se o token foi substituído há até 30 segundos, a tentativa é só recusada, sem invalidar a família (duas abas renovando ao mesmo tempo, ou resposta perdida na rede). | #20 |
| RN10 | O logout invalida no servidor o token de renovação daquele dispositivo. | #20 |
| RN11 | Só cadastro, login, renovação, health e documentação da API são públicos. Todo o resto exige um token de acesso válido. | #19 |
| RN12 | A senha não pode estar na lista de senhas comuns ou vazadas, nem conter o nome do serviço ou o e-mail do leitor. A recusa diz o motivo. | #19 |
| RN13 | Depois do cadastro, o leitor recebe um e-mail com um link de confirmação válido por 24 horas. Ele pode usar o app sem confirmar, com um aviso na tela. Ações públicas (criar ligações e votar, Módulos 4 e 5) vão exigir e-mail confirmado. | #24 |
| RN14 | O leitor pode pedir um novo e-mail de confirmação no máximo uma vez por minuto. Um link novo invalida os anteriores. | #24 |
| RN15 | Ao pedir a recuperação de senha, a resposta é sempre a mesma, exista ou não uma conta com o e-mail: "Se houver uma conta com esse e-mail, enviamos um link para criar uma nova senha". O link vale por 1 hora e só pode ser usado uma vez. Um link novo invalida os anteriores. | #24 |
| RN16 | A nova senha segue a RN04 e a RN12. Ao trocar a senha, todas as sessões do leitor são encerradas, em todos os dispositivos, e ele precisa entrar de novo. Trocar a senha pelo link também confirma o e-mail, porque prova que o leitor tem acesso a ele. | #24 |

## Livros (Módulo 2)

| RN | Regra | Issue |
| --- | --- | --- |
| | | |

## Estante (Módulo 3)

| RN | Regra | Issue |
| --- | --- | --- |
| | | |

## Ligações (Módulo 4)

| RN | Regra | Issue |
| --- | --- | --- |
| | | |

## Votos (Módulo 5)

| RN | Regra | Issue |
| --- | --- | --- |
| | | |
