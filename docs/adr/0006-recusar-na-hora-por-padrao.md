# 0006: Recusar a ligação na hora, por padrão

**Status:** aceita em 2026-12-11. Substitui a [0003](0003-deixar-tocando-por-padrao.md).

## Contexto

A ADR 0003 escolheu deixar tocando para quem liga. No emulador com Android 16, esse modo bloqueia a ligação, mas ela continua existindo na rede. Quando quem liga desiste, o Android a registra de novo, agora como perdida, e o app Telefone mostra o aviso de chamada perdida. Isso acontece mesmo com `setSkipNotification(true)`.

Ao recusar na hora, não houve aviso, e o histórico do telefone ficou com um só registro.

Apagar o aviso depois que ele aparece exigiria acesso a todas as notificações do aparelho.

## Decisão

Recusar na hora por padrão, com uma opção nas configurações para deixar tocando.

## Consequências

- Uma ligação bloqueada não deixa aviso de chamada perdida.
- A linha é liberada logo em seguida.
- Quem liga pode perceber a recusa ou cair na caixa postal. Não temos evidência de que isso aumente novas ligações.
- Quem escolher deixar tocando recebe um aviso de chamada perdida a cada bloqueio.
