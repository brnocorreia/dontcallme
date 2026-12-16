# Como contribuir

Este guia é para quem quer relatar um problema ou mexer no código. Para conhecer o app, veja o [README](README.md).

- [Relatar um problema ou sugerir algo](#relatar-um-problema-ou-sugerir-algo)
- [Enviar uma mudança](#enviar-uma-mudança)
- [Entender o projeto](#entender-o-projeto)
- [Preparar o ambiente](#preparar-o-ambiente)
- [Compilar e instalar](#compilar-e-instalar)
- [Simular ligações](#simular-ligações)
- [Lançar uma versão](#lançar-uma-versão)

> [!IMPORTANT]
> O repositório é público. Não inclua números de telefone reais, backups da lista, logs do aparelho nem chaves de assinatura em issues, prints ou commits.

## Relatar um problema ou sugerir algo

[Abra uma issue](https://github.com/brnocorreia/dontcallme/issues/new). Para um problema, informe:

- o modelo do celular e a versão do Android;
- a versão do app, no fim de Configurações;
- o que você fez, o que esperava e o que aconteceu;
- se havia pausa ou rotina ligada, quando uma ligação tocou ou foi bloqueada sem querer.

Esconda os números nos prints. Se o formato do número importar, troque os dígitos finais.

## Enviar uma mudança

1. Para algo maior que uma correção, abra uma issue antes, para combinar a ideia. Veja também o que está [fora do escopo](docs/spec.md#fora-do-escopo).
2. Faça um fork e crie um branch a partir da `main`.
3. Faça a mudança e confira no emulador, com [ligações simuladas](#simular-ligações). O projeto [não tem testes automatizados](docs/adr/0004-sem-testes-automatizados.md), então essa conferência é o que evita regressões.
4. Abra o PR em português, com o título no formato dos commits: `feat: ...`, `fix: ...`, `docs: ...` ou `ci: ...`.

Na descrição do PR, conte:

- **Resumo:** o que muda para quem usa o app;
- **Evidências:** o que você testou e o resultado, com prints se a tela mudou;
- **Não verificado:** o que faltou testar, como algo que só um aparelho real confirma;
- **Risco do merge:** o que pode dar errado.

Antes de enviar, confira:

- [ ] `./gradlew assembleDebug` passa.
- [ ] Textos novos estão em inglês (`values`), português (`values-pt`) e espanhol (`values-es`).
- [ ] A tela funciona nos temas claro e escuro.
- [ ] Se o comportamento mudou, a [spec](docs/spec.md) também mudou.
- [ ] Se o banco mudou, a versão subiu, há migração e o novo esquema em `app/schemas` está no commit.
- [ ] O app continua sem pedir internet nem acesso aos contatos.

## Entender o projeto

O app é feito em Kotlin, com Jetpack Compose e Room. O Android consulta o app a cada ligação de um número fora dos contatos, e o app responde se ela toca ou não.

- [Spec](docs/spec.md): o que o app faz, as regras e o vocabulário.
- [Decisões de arquitetura](docs/adr/README.md): por que é feito assim.

A ligação toca na primeira destas condições que for verdadeira. Se nenhuma for, é bloqueada:

1. o número está nos contatos;
2. é 190, 192 ou 193;
3. está na lista de liberados, por número exato ou prefixo;
4. há uma pausa em vigor;
5. está fora do horário das rotinas, se houver alguma ligada;
6. recebeu uma ligação sua dentro do prazo de retorno.

O código fica em `app/src/main/kotlin/io/github/brnocorreia/dontcallme/`:

| Onde | O que tem |
|---|---|
| `CallFilterService.kt` | recebe a ligação do Android e responde |
| `CallDecision.kt` | a regra acima, sem depender do Android |
| `PhoneNumber.kt`, `AllowedPattern.kt` | formatos de número e prefixos |
| `Blocking.kt`, `Pause.kt`, `Schedule.kt` | pausa e rotinas |
| `PauseWidget.kt`, `PauseTileService.kt` | widget e Configurações Rápidas |
| `data/` | banco local e preferências |
| `ui/` | telas, tema e mascote |

O Android espera no máximo 5 segundos pela resposta. Por isso, nada lento pode entrar antes dela em `CallFilterService`.

## Preparar o ambiente

- Android Studio, que já traz o Java usado na compilação.
- Pelo SDK Manager: Android SDK Platform 37.0, Build-Tools 36.0.0 e uma imagem de emulador com Android 16 (API 36).
- O Gradle não precisa ser instalado: `./gradlew` baixa a versão certa.

Na linha de comando, informe onde estão o Java e o SDK. No Mac, com os caminhos padrão:

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$PATH:$ANDROID_HOME/platform-tools"
```

## Compilar e instalar

Com o emulador aberto ou o aparelho no cabo, com a depuração USB ativada:

```sh
./gradlew installDebug
adb shell am start -n io.github.brnocorreia.dontcallme/.MainActivity
```

Para só gerar os APKs, em `app/build/outputs/apk/`:

```sh
./gradlew assembleDebug     # versão de desenvolvimento
./gradlew assembleRelease   # código reduzido
```

Na sua máquina, o APK de release sai sem assinatura e só pode ser instalado depois de assinado. A chave fica fora do repositório.

## Simular ligações

Use só números fictícios e **nunca** disque 190, 192 ou 193, nem no emulador.

1. Abra o app, toque em **Ativar proteção** e escolha o Don't Call Me. A tela Início passa a mostrar "Proteção ativa".
2. Simule uma ligação recebida e consulte o estado do telefone:

   ```sh
   adb emu gsm call 11900000000
   sleep 2
   adb shell dumpsys telephony.registry | grep mCallState   # 0 = nada, 1 = tocando, 2 = em ligação
   ```

3. Se a ligação estiver tocando, encerre:

   ```sh
   adb emu gsm cancel 11900000000
   ```

| Situação | Resultado esperado |
|---|---|
| Número fora dos contatos, proteção ativa | `mCallState=0`, nada na tela e nenhum aviso de chamada perdida |
| Número em Liberados, exato ou por prefixo | `mCallState=1` e a chamada aparece |
| Número salvo nos contatos do emulador | `mCallState=1` e a chamada aparece |
| Ligação recebida de 190, 192 ou 193 | `mCallState=1` e a chamada aparece |
| Bloqueio pausado | `mCallState=1` e a chamada aparece |
| Fora do horário das rotinas | `mCallState=1` e a chamada aparece |
| Retorno de um número discado dentro do prazo | `mCallState=1` e a chamada aparece |
| Proteção inativa | `mCallState=1` e a chamada aparece |

O estado pode passar por 1 por um instante, enquanto o Android consulta o app. Para ver a resposta do app à última ligação:

```sh
adb shell dumpsys telecom | grep SCREENING_COMPLETED | tail -1   # Reject = bloqueada
```

Para simular uma ligação feita, use um número com DDD e sem `+55`, que o emulador não completa:

```sh
adb shell am start -a android.intent.action.CALL -d tel:11900000000
adb shell input keyevent KEYCODE_ENDCALL
```

A ligação bloqueada continua no histórico do app Telefone. O emulador não simula números ocultos.

O emulador não informa o nome nem a cidade de quem liga. Para simular, permita **Mostrar nome e cidade de quem liga**, bloqueie uma ligação, preencha o registro do Android e reabra o app:

```sh
adb shell "content update --uri content://call_log/calls --bind asserted_display_name:s:Empresa --bind geocoded_location:s:Salvador --where 'type=6'"
```

Para rodar a verificação diária na hora, sem esperar:

```sh
adb shell cmd jobscheduler run -f io.github.brnocorreia.dontcallme 1
```

Para adicionar o botão de pausa às Configurações Rápidas sem arrastá-lo:

```sh
adb shell cmd statusbar add-tile io.github.brnocorreia.dontcallme/.PauseTileService
```

## Lançar uma versão

Só para quem mantém o projeto. Com a `main` atualizada, crie e envie uma tag no formato `vX.Y.Z`:

```sh
git tag v0.2.0
git push origin v0.2.0
```

O [workflow de release](.github/workflows/release.yml) compila, assina e publica estes arquivos:

| Arquivo | Para quê |
|---|---|
| `dontcallme-X.Y.Z.apk` | instalar com `adb install -r` |
| `dontcallme.apk` | o mesmo APK com nome fixo, para o botão de download do site |
| `dontcallme-X.Y.Z.aab` | enviar à Play Store |
| `mapping-X.Y.Z.txt.gz` | decifrar erros do código reduzido |
| `SHA256SUMS` | conferir os downloads |

A versão vem só da tag, e não há número para alterar no código. Builds locais aparecem como `0.0.0-dev`. Use sempre uma versão maior que a anterior: o Android não instala uma menor por cima.
