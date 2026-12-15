<div align="center">

<img src="docs/images/mascote-dormindo.svg" width="112" alt="Mascote do Don't Call Me dormindo">

# Don't Call Me

**Se não está nos seus contatos, não toca.**

Um app Android que recusa ligações de desconhecidos antes de o celular tocar.<br>
Gratuito, de código aberto e sem acesso à internet.

[**Baixar**](https://github.com/brnocorreia/dontcallme/releases/latest) · [Instalar](#instalar) · [Dúvidas](#dúvidas) · [Contribuir](CONTRIBUTING.md)

<br>

<img src="docs/images/inicio.png" width="250" alt="Tela Início com a proteção ativa e as opções de pausa">
&nbsp;&nbsp;
<img src="docs/images/historico.png" width="250" alt="Histórico de ligações bloqueadas, com um botão para liberar cada número">
&nbsp;&nbsp;
<img src="docs/images/liberados.png" width="250" alt="Lista de liberados com banco, médica, escola e portaria">

</div>

## Por que existe

O telemarketing liga o dia todo, e o filtro do Android avisa que é spam, mas o celular toca do mesmo jeito. Bloquear número por número não adianta, porque cada ligação vem de um diferente.

O Don't Call Me inverte a lógica: em vez de adivinhar quem é spam, deixa tocar só quem você conhece. O resto é recusado na hora, sem som e sem aviso de chamada perdida.

## Quem consegue ligar para você

- **Seus contatos**, sem cadastrar nada no app.
- **Os números que você liberar**, como a escola, a portaria ou todos os ramais de uma empresa.
- **Quem você chamou há pouco tempo.** Ligou para o encanador? Ele pode retornar por 7 dias. Dá para mudar para 1 ou 30 dias, ou desligar.
- **Emergência.** 190, 192 e 193 nunca são bloqueados.

## O que dá para fazer

<table>
<tr>
<td width="270"><img src="docs/images/pausa.png" width="250" alt="Tela Início com o bloqueio pausado por 1 hora"></td>
<td>

### Pausar quando espera alguém

Vem entregador? Pause por 30 minutos, 1 hora, até o fim do dia ou pelo tempo que quiser. O bloqueio volta sozinho.

Você também pode pausar por 1 hora com um toque, pelo widget ou pelas Configurações Rápidas.

</td>
</tr>
<tr>
<td><img src="docs/images/rotinas.png" width="250" alt="Tela Rotinas com horários de trabalho, noite e fim de semana"></td>
<td>

### Escolher os horários

Crie rotinas para bloquear só no trabalho, à noite ou nos fins de semana. Fora delas, todas as ligações tocam.

Sem nenhuma rotina, o bloqueio vale o tempo todo.

</td>
</tr>
<tr>
<td><img src="docs/images/detalhes.png" width="250" alt="Detalhes de uma ligação bloqueada, com nome, estado e outras ligações do mesmo número"></td>
<td>

### Ver quem tentou ligar

O histórico guarda os bloqueios dos últimos 90 dias. Toque em uma ligação para ver de onde veio e quantas vezes o número insistiu.

Era alguém importante? Libere com um toque.

</td>
</tr>
</table>

### Liberar sem salvar nos contatos

Adicione o número e um apelido para lembrar de quem é. Para uma empresa com vários ramais, libere só o começo do número.

### Acompanhar pela tela inicial

<img src="docs/images/widget.png" width="440" alt="Widget com a proteção ativa, 7 ligações bloqueadas nas últimas 24 horas e o botão Pausar 1 h">

O widget mostra se a proteção está ativa e quantas ligações foram bloqueadas nas últimas 24 horas.

### Saber o estado só de olhar

| <img src="docs/images/mascote-dormindo.svg" width="88" alt="Mascote dormindo"> | <img src="docs/images/mascote-acordado.svg" width="88" alt="Mascote acordado"> | <img src="docs/images/mascote-assustado.svg" width="88" alt="Mascote assustado"> |
|:---:|:---:|:---:|
| **Dormindo** | **Acordado** | **Assustado** |
| Proteção ativa | Em pausa ou fora do horário | Proteção inativa |

O app tem tema claro e escuro e está em português, inglês e espanhol.

## Privacidade

- **Sem internet.** O app não pede essa permissão ao Android, então não tem como enviar seus dados.
- **Sem acesso aos contatos.** Quem confere se o número está neles é o próprio Android.
- **Sem conta, anúncios ou rastreamento.**
- **Nome e cidade de quem liga são opcionais.** Se você permitir, o app consulta no registro de chamadas do Android só as ligações que ele bloqueou.

Como o código é aberto, qualquer pessoa pode [conferir](app/src/main/AndroidManifest.xml).

## Instalar

Você precisa de um celular com **Android 14 ou mais recente**, um computador e um cabo USB. O app ainda não está na Play Store.

1. No computador, baixe o arquivo `.apk` da [versão mais recente](https://github.com/brnocorreia/dontcallme/releases/latest) e o [ADB](https://developer.android.com/tools/releases/platform-tools?hl=pt-br), a ferramenta do Google para instalar apps pelo cabo.
2. No celular, [ative a depuração USB](https://developer.android.com/studio/debug/dev-options?hl=pt-br) e conecte o cabo.
3. No terminal, na pasta do arquivo baixado, rode o comando abaixo com o nome do seu arquivo. Aceite o aviso que aparecer no celular.

   ```sh
   adb install -r dontcallme-0.2.0.apk
   ```

4. Abra o app, toque em **Ativar proteção** e escolha o **Don't Call Me**.

Pronto: quando o mascote dormir, a proteção está ativa. Para atualizar, repita os passos 1 e 3. Seus dados são mantidos.

## Dúvidas

<details>
<summary><b>E se eu perder uma ligação importante?</b></summary><br>

Ela fica no histórico do app, e você pode liberar o número ali mesmo. Se estiver esperando uma ligação de um número que não conhece, pause o bloqueio.

</details>

<details>
<summary><b>O que acontece com quem liga?</b></summary><br>

A ligação é recusada na hora. Seu celular não toca, não vibra e não mostra chamada perdida. Você pode receber uma notificação silenciosa a cada bloqueio, ou desligá-la.

</details>

<details>
<summary><b>E se eu ligar para a emergência?</b></summary><br>

O app foi feito para pausar o bloqueio por 2 horas quando você liga para 190, 192 ou 193, porque o retorno pode vir de outro número. Isso ainda não foi confirmado em um aparelho real. Depois de uma ligação dessas, confira no app se o bloqueio está pausado.

</details>

<details>
<summary><b>Números ocultos são bloqueados?</b></summary><br>

Sim, exceto durante uma pausa ou fora do horário das rotinas.

</details>

<details>
<summary><b>Funciona com WhatsApp e SMS?</b></summary><br>

Não. O app só trata de ligações telefônicas.

</details>

<details>
<summary><b>Funciona fora do Brasil?</b></summary><br>

As regras de número e de emergência são as do Brasil. A interface está em três idiomas, mas o app não foi pensado para outros países.

</details>

<details>
<summary><b>Por que a ligação bloqueada ainda aparece no app Telefone?</b></summary><br>

O Android não permite que apps comuns escondam ligações do histórico do telefone.

</details>

## Contribuir

Encontrou um problema ou tem uma ideia? [Abra uma issue](https://github.com/brnocorreia/dontcallme/issues/new). Não é preciso programar, mas **não publique números de telefone reais**.

Para mexer no código, comece pelo [guia de contribuição](CONTRIBUTING.md).

## Licença

[MIT](LICENSE). A fonte [Bricolage Grotesque](https://github.com/ateliertriay/bricolage), embutida no app, usa a [SIL Open Font License](docs/licenses/bricolage-grotesque-OFL.txt).
