# Don't Call Me

App Android pessoal que bloqueia, **antes de tocar**, ligações de números que não estão nos contatos. Feito em Kotlin, sem root e sem acesso à internet.

> Em desenvolvimento. As versões ficam em [Releases](https://github.com/brnocorreia/dontcallme/releases).

## Como decide

Uma ligação toca se o número:

1. está nos contatos;
2. é de emergência (190, 192 ou 193);
3. está na lista de liberados, por número exato ou prefixo;
4. chegou durante uma pausa do bloqueio;
5. chegou fora do horário das rotinas, se houver alguma ligada;
6. recebeu uma ligação sua recentemente (7 dias por padrão).

Nos demais casos, é bloqueada.

## Documentação

- [Spec](docs/spec.md): o que o app faz
- [Decisões de arquitetura](docs/adr/README.md): por que é feito assim

## Desenvolvimento

### Preparar

- Android Studio, que já traz o Java usado na compilação.
- Pelo SDK Manager: Android SDK Platform 37.0, Build-Tools 36.0.0 e uma imagem de emulador com Android 16 (API 36).
- O Gradle não precisa ser instalado: `./gradlew` baixa a versão certa.

Na linha de comando, informe onde estão o Java e o SDK. No Mac, com os caminhos padrão:

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$PATH:$ANDROID_HOME/platform-tools"
```

### Compilar e instalar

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

### Lançar uma versão

Com a `main` atualizada, crie e envie uma tag no formato `vX.Y.Z`:

```sh
git tag v0.2.0
git push origin v0.2.0
```

O [workflow de release](.github/workflows/release.yml) compila, assina e publica estes arquivos:

| Arquivo | Para quê |
|---|---|
| `dontcallme-X.Y.Z.apk` | instalar com `adb install -r` |
| `dontcallme-X.Y.Z.aab` | enviar à Play Store |
| `mapping-X.Y.Z.txt.gz` | decifrar erros do código reduzido |
| `SHA256SUMS` | conferir os downloads |

A versão vem só da tag, e não há número para alterar no código. Builds locais aparecem como `0.0.0-dev`. Use sempre uma versão maior que a anterior: o Android não instala uma menor por cima.

### Simular ligações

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

## Privacidade

O repositório é público. Não versione chave de assinatura, números de telefone reais, backups da lista nem logs do aparelho.

## Licença

[MIT](LICENSE). A fonte [Bricolage Grotesque](https://github.com/ateliertriay/bricolage), embutida no app, usa a [SIL Open Font License](docs/licenses/bricolage-grotesque-OFL.txt).
