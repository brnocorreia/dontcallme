# 0004: Adiar os testes automatizados

**Status:** aceita em 2026-12-11

## Contexto

É um app pessoal, com um único usuário. O foco agora é ter uma versão funcionando.

## Decisão

Não escrever testes automatizados por enquanto. Cada entrega é verificada manualmente no emulador.

## Consequências

- Regressões só aparecem na verificação manual.
- A regra de decisão e a normalização de números ficam em funções puras, sem dependência do Android. Se os testes voltarem, começam por elas.
