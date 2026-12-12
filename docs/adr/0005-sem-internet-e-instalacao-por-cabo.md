# 0005: Sem internet e com instalação por cabo

**Status:** aceita em 2026-12-11

## Contexto

O app lida com números de telefone e histórico de ligações. Além disso, desde setembro de 2026 o Android exige verificação do desenvolvedor para instalar apps no Brasil. A instalação por ADB continua permitida.

## Decisão

Não declarar a permissão de internet, desligar o backup automático e instalar por ADB.

## Consequências

- O app não consegue enviar dados para fora do aparelho.
- O backup da lista de liberados é manual, por arquivo.
- Atualizar exige cabo e a mesma chave de assinatura. Perder a chave obriga a desinstalar o app e apaga os dados.
- A chave fica fora do repositório.
