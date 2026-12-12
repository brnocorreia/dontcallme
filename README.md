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

O APK de release sai sem assinatura e só pode ser instalado depois de assinado. A chave fica fora do repositório.

### Simular ligações

Com o emulador aberto, simule uma ligação recebida:

```sh
adb emu gsm call 11900000000
adb emu gsm cancel 11900000000
```

## Privacidade

O repositório é público. Não versione chave de assinatura, números de telefone reais, backups da lista nem logs do aparelho.

## Licença

[MIT](LICENSE)
