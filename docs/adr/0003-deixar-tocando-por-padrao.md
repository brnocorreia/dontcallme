# 0003: Deixar tocando para quem liga, por padrão

**Status:** substituída pela [0006](0006-recusar-na-hora-por-padrao.md) em 2026-12-11

## Contexto

Ao bloquear, o app pode recusar a ligação na hora ou apenas escondê-la, e quem liga continua ouvindo chamar. Nos dois casos, o celular não toca.

Recusar indica que há alguém do outro lado. Não temos evidência de que deixar tocando reduza novas ligações.

## Decisão

Deixar tocando por padrão, com uma opção nas configurações para recusar na hora.

## Consequências

- Quem liga não percebe o bloqueio.
- A ligação continua existindo na rede até a pessoa desistir ou cair na caixa postal. Outra ligação nesse intervalo pode encontrar a linha ocupada. Isso será verificado no S23 FE.
- Se a linha ficar ocupada, o usuário troca a opção, sem mudança no código.
