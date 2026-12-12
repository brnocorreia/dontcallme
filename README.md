# Don't Call Me

App Android pessoal que bloqueia, **antes de tocar**, ligações de números que não estão nos contatos. Feito em Kotlin, sem root e sem acesso à internet.

> Em desenvolvimento. Ainda não há versão instalável.

## Como decide

Uma ligação toca se o número:

1. está nos contatos;
2. é de emergência (190, 192 ou 193);
3. está na lista de liberados, por número exato ou prefixo;
4. chegou durante uma pausa do bloqueio;
5. recebeu uma ligação sua recentemente (7 dias por padrão).

Nos demais casos, é bloqueada.

## Documentação

- [Spec](docs/spec.md): o que o app faz
- [Decisões de arquitetura](docs/adr/README.md): por que é feito assim

## Desenvolvimento

Requer Android Studio e um emulador com Android 16 (API 36). Com o emulador aberto, simule uma ligação recebida:

```sh
adb emu gsm call 11900000000
adb emu gsm cancel 11900000000
```

## Privacidade

O repositório é público. Não versione chave de assinatura, números de telefone reais, backups da lista nem logs do aparelho.

## Licença

[MIT](LICENSE)
