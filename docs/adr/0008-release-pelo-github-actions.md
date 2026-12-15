# 0008: Publicar versões pelo GitHub Actions, a partir de tags

**Status:** aceita em 2026-12-15

## Contexto

Gerar uma versão exigia compilar e assinar à mão, no único computador com a chave. O app também pode ir para lojas no futuro, e a Play Store exige o formato AAB.

## Decisão

Uma tag `vX.Y.Z` dispara um workflow que compila, assina e publica o APK e o AAB na release do GitHub. A versão vem da tag e não fica no código. O workflow não roda em push nem em PR.

A chave de assinatura e a senha ficam também no GitHub, como secrets do environment `release`, que só aceita tags `v*`.

## Consequências

- Quem puder criar tags no repositório pode publicar uma versão assinada.
- O GitHub não devolve o valor de um secret. A cópia local da chave continua sendo o backup e não pode ser perdida.
- O workflow confere o certificado antes de publicar, porque outra chave obrigaria a desinstalar o app e apagaria os dados.
- Não há cache: o de uma tag não pode ser lido por outra.
- Se o app for para a Play Store, esta chave deve ser cadastrada no Play App Signing. Com outra, quem instalou pelo GitHub não consegue atualizar pela loja.
- A instalação por cabo continua como na [0005](0005-sem-internet-e-instalacao-por-cabo.md).
