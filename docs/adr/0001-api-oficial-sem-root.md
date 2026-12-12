# 0001: Usar a API oficial de triagem, sem root

**Status:** aceita em 2026-12-11

## Contexto

O app precisa impedir que o celular toque. O aparelho é pessoal, então root e acessos de baixo nível eram opções.

O Android oferece o `CallScreeningService`: o sistema consulta o app antes de tocar e aceita bloquear a ligação. O usuário só precisa escolher o app como "Identificador de chamadas e spam".

## Decisão

Usar o `CallScreeningService`, sem root.

## Consequências

- O Knox continua intacto, e Samsung Wallet e apps de banco seguem funcionando.
- Só um app por vez pode ocupar esse papel, e o usuário pode perdê-lo sem perceber. Por isso há uma verificação diária.
- Se o app não responder em 5 segundos, a ligação toca.
- As ligações bloqueadas aparecem no histórico do telefone.
- O comportamento foi conferido na documentação e no código do Android 16 puro. A Samsung pode diferir, o que será verificado no S23 FE.
