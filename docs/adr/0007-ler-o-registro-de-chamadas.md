# 0007: Ler o nome e a cidade no registro de chamadas

**Status:** aceita em 2026-12-12

## Contexto

O nome de quem liga ajuda a decidir se vale liberar o número. O Android não o entrega a apps de triagem: informa só número, horários e verificação de origem.

O nome enviado pela operadora e a cidade do número ficam no registro de chamadas, que exige a permissão `READ_CALL_LOG`. No S23 FE com Android 16, as ligações bloqueadas pelo app tinham os dois. A coluna do nome, `preferred_display_name`, é oficial desde o Android 17, mas já existe nesse aparelho.

A permissão abrange o registro inteiro. O Android não oferece acesso só às ligações bloqueadas.

## Decisão

Declarar `READ_CALL_LOG` como permissão opcional e ler só as linhas das ligações bloqueadas pelo app. Nome e cidade são copiados para o histórico do app.

## Consequências

- Sem a permissão, tudo funciona como antes, sem nome e com o estado do DDD no lugar da cidade.
- Os dados continuam no aparelho, porque o app não acessa a internet ([0005](0005-sem-internet-e-instalacao-por-cabo.md)).
- Contatos continuam tocando sem passar pelo app. Isso depende de `READ_CONTACTS`, que segue fora ([0002](0002-sem-permissao-de-contatos.md)).
- O registro é gravado depois da resposta do app. A notificação de bloqueio sai na hora e recebe o nome em seguida.
- O nome nem sempre vem, e pode ser só o da operadora de quem liga.
- O chip que recebeu a ligação fica de fora: o nome dele exigiria mais uma permissão.
