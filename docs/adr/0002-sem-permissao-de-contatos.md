# 0002: Não pedir acesso aos contatos

**Status:** aceita em 2026-12-11

## Contexto

Contatos salvos devem sempre tocar. O Android já faz essa consulta: se o app **não** tem `READ_CONTACTS`, o sistema deixa a ligação de um contato passar sem consultar o app.

## Decisão

Não declarar `READ_CONTACTS`.

## Consequências

- Contatos tocam mesmo que o app esteja com defeito.
- Não é preciso comparar números com a agenda nem manter cópia dela.
- O app não mostra nomes de contatos nem importa liberados da agenda.
- Adicionar essa permissão no futuro muda a regra: o app passaria a ser consultado também para contatos e os bloquearia se não os tratasse.
