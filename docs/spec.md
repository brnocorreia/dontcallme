# Spec: Don't Call Me

## Problema

Recebo ligações de telemarketing o dia todo. O filtro do Android marca as chamadas como spam, mas o celular toca do mesmo jeito. Filtrar por prefixo não resolve: o 0303 deixou de ser obrigatório para telemarketing em 2025.

## Solução

Um app leve que bloqueia toda ligação de número que não está nos contatos, antes de o celular tocar. Para não perder ligações legítimas, há uma lista de liberados, uma pausa temporária e a liberação automática de números para os quais liguei há pouco tempo.

## Vocabulário

| Termo | Significado |
|---|---|
| **Desconhecido** | Número que não está nos contatos |
| **Liberado** | Entrada da lista do usuário: número exato ou prefixo |
| **Bloqueio** | O celular não toca nem mostra a chamada |
| **Pausa** | Período em que nada é bloqueado, com hora para acabar ou até o usuário reativar o bloqueio |
| **Rotina** | Dias e horários em que o bloqueio funciona |
| **Fora do horário** | Momento em que há rotinas ligadas, mas nenhuma está em vigor. Nada é bloqueado |
| **Retorno** | Ligação recebida de um número para o qual liguei há pouco tempo |
| **Proteção ativa** | O app é o filtro de chamadas padrão do Android |

## Regra de decisão

Avaliada nesta ordem. A primeira condição verdadeira deixa a ligação tocar:

1. O número está nos contatos. Quem resolve é o Android, sem consultar o app.
2. O número é 190, 192 ou 193.
3. O número corresponde a um liberado.
4. Há uma pausa em vigor.
5. Está fora do horário das rotinas.
6. É um retorno dentro do prazo configurado.

Se nenhuma valer, a ligação é bloqueada. Números ocultos só tocam durante uma pausa ou fora do horário.

## Histórias de usuário

### Bloqueio
1. Como usuário, quero que ligações de desconhecidos não toquem, para não ser interrompido.
2. Como usuário, quero que meus contatos toquem sempre, sem cadastrar nada no app.
3. Como usuário, quero que números ocultos também sejam bloqueados.
4. Como usuário, quero que a ligação bloqueada seja recusada na hora, para não receber aviso de chamada perdida.
5. Como usuário, quero poder trocar esse comportamento por deixar tocando para quem liga, para não sinalizar que o número está ativo.
6. Como usuário de dois chips, quero a mesma regra nos dois.

### Liberados
7. Como usuário, quero liberar um número exato, para receber ligações dele sem salvá-lo nos contatos.
8. Como usuário, quero liberar um prefixo, para aceitar todos os ramais de uma empresa.
9. Como usuário, quero dar um apelido a um liberado, para lembrar de quem é.
10. Como usuário, quero editar e remover liberados.
11. Como usuário, quero digitar o número em qualquer formato usual e ele funcionar.
12. Como usuário, quero exportar e importar a lista por arquivo, para não perdê-la ao trocar de aparelho.

### Pausa
13. Como usuário, quero pausar por 1 hora com um toque nas Configurações Rápidas, para quando espero um entregador.
14. Como usuário, quero escolher no app entre 30 min, 1 h, 4 h, até o fim do dia, outro tempo à minha escolha ou até eu reativar.
15. Como usuário, quero que o bloqueio volte sozinho ao fim da pausa.
16. Como usuário, quero encerrar a pausa antes da hora.

### Retorno e emergência
17. Como usuário, quero que números para os quais liguei possam me retornar.
18. Como usuário, quero configurar esse prazo (1, 7 ou 30 dias) ou desligar o recurso.
19. Como usuário, quero que 190, 192 e 193 nunca sejam bloqueados.
20. Como usuário, quero que ligar para 190, 192 ou 193 pause o bloqueio por 2 horas, porque o retorno pode vir de outro número.

### Acompanhamento
21. Como usuário, quero ver o histórico do que foi bloqueado nos últimos 90 dias.
22. Como usuário, quero liberar um número do histórico com um toque.
23. Como usuário, quero uma notificação silenciosa a cada bloqueio, com opção de desligar.
24. Como usuário, quero ver na tela inicial se a proteção está ativa.
25. Como usuário, quero ser avisado se a proteção deixar de funcionar, e reativá-la com um toque.
26. Como usuário, quero uma notificação silenciosa enquanto o bloqueio está pausado, com um botão para encerrar a pausa e opção de desligar.
27. Como usuário, quero um widget que mostre o estado da proteção e quantas ligações foram bloqueadas nas últimas 24 horas, e pause ou encerre a pausa com um toque.
28. Como usuário, quero tocar em uma ligação do histórico para ver os detalhes dela, liberar o número ou excluí-la do histórico.
29. Como usuário, quero ver o nome e a cidade de quem ligou, quando existirem, para decidir se vale liberar.

### Rotinas
30. Como usuário, quero escolher os dias e as faixas de horário em que o bloqueio funciona, para receber qualquer ligação no resto do tempo.
31. Como usuário, quero ligar e desligar uma rotina sem apagá-la.
32. Como usuário, quero abrir as rotinas pela tela inicial e ver quais estão ligadas.

## Decisões de implementação

- **Filtro de chamadas:** serviço de triagem oficial do Android, com o app no papel de "Identificador de chamadas e spam" ([ADR 0001](adr/0001-api-oficial-sem-root.md)).
- **Contatos:** o app não pede acesso aos contatos ([ADR 0002](adr/0002-sem-permissao-de-contatos.md)).
- **Modo padrão:** recusar na hora ([ADR 0006](adr/0006-recusar-na-hora-por-padrao.md)).
- **Decisão isolada:** uma função pura recebe número, liberados, estado do bloqueio (pela pausa e pelas rotinas), ligações feitas, configurações e hora atual, e devolve "tocar" ou "bloquear" com o motivo. O serviço só junta os dados e aplica o resultado.
- **Tempo de resposta:** o Android espera no máximo 5 segundos. Sem resposta, a ligação toca. A decisão usa só dados locais e responde antes de gravar o histórico.
- **Normalização:** `+55`, `0055`, `0` com DDD e `0` com operadora e DDD equivalem ao mesmo número nacional. Prefixos como 0800, 0300, 0303, 0500 e 0900 mantêm o zero. Números curtos e de outros países não são alterados.
- **Prefixos:** escritos com `*` no fim, por exemplo `113003*`. O `*` sozinho não é aceito.
- **Ligações feitas:** o Android informa o app quando o usuário liga para um desconhecido. O app grava número e hora, e apaga os registros com mais de 30 dias. Com o recurso desligado, nada é gravado.
- **Histórico:** o app grava número, hora e verificação de origem de cada bloqueio, e apaga os registros com mais de 90 dias ao bloquear uma ligação e ao abrir a tela Início.
- **Detalhes da ligação:** hora, tipo do número (celular, fixo, 0800, 0303 ou internacional) e estado, deduzidos dos dígitos, quantas vezes o número foi bloqueado e as outras 3 ligações mais recentes dele. A verificação de origem só aparece quando a operadora a informa. Com a permissão, o nome vai para o topo e a cidade fica no lugar do estado. A verificação é só informativa e não muda a decisão.
- **Nome e cidade de quem liga:** copiados do registro de chamadas do Android, só das ligações bloqueadas pelo app, com permissão opcional ([ADR 0007](adr/0007-ler-o-registro-de-chamadas.md)). O pedido aparece nos detalhes de uma ligação até a primeira resposta e continua em Configurações. O nome também aparece na lista e na notificação, e vira o apelido ao liberar o número.
- **Notificação de bloqueio:** silenciosa e agrupada, com as 8 mais recentes. Tocar nela abre o Histórico, que remove todas ao ser aberto. Vem ligada. Desligá-la não afeta o aviso de proteção inativa.
- **Notificação de pausa:** silenciosa, com o tempo restante e o botão **Encerrar pausa**. O próprio Android a remove na hora do fim. Vem ligada e só aparece com a proteção ativa. Volta ao reiniciar o aparelho, mas não ao abrir o app, para respeitar quem a dispensou. Em uma pausa sem fim, não há tempo restante, e a verificação diária a mostra de novo mesmo se tiver sido dispensada, para o bloqueio não ficar desligado por esquecimento.
- **Widget:** mostra o estado com o mascote e as cores dele, no tema do aparelho. Com a proteção ativa, mostra também quantas ligações foram bloqueadas nas últimas 24 horas, se houver alguma. O botão pausa por 1 hora ou encerra a pausa. Configurações oferece adicioná-lo à tela inicial; removê-lo é pela própria tela inicial. No fim da pausa, ou quando um bloqueio completa 24 horas, pode demorar até 10 minutos para atualizar, porque o app não pede permissão de alarme exato. Por isso, na pausa, ele mostra a hora em que o bloqueio volta.
- **Pausa:** guardada como hora de término, sem tarefa agendada para religar o bloqueio. O tempo escolhido pelo usuário vai de 5 minutos a 7 dias. Se duas pausas coincidirem, vale a que termina mais tarde; a sem fim vale mais que qualquer outra. Quando o bloqueio não volta no mesmo dia, o app mostra também o dia.
- **Rotinas:** cada uma tem dias, uma ou mais faixas e um interruptor. Elas se somam: basta uma em vigor para bloquear. Sem nenhuma ligada, o bloqueio vale o tempo todo. Uma faixa que termina antes de começar vai até o dia seguinte e conta pelo dia em que começa. O cálculo é feito a cada ligação, sem tarefa agendada.
- **Pausa e rotinas:** a pausa vale mais que as rotinas. Se ela terminar fora do horário, o app mostra o início da próxima rotina como a hora em que o bloqueio volta.
- **Fora do horário:** aparece no Início, no widget e nas Configurações Rápidas, sem botão de pausa, porque não há o que pausar. Não gera notificação, para não incomodar todo dia.
- **Emergência:** ligar para 190, 192 ou 193 inicia a pausa de 2 horas mesmo com o retorno de ligações desligado. O Início mostra o motivo.
- **Verificação diária:** uma tarefa confere se a proteção está ativa e notifica se não estiver. Também lembra de uma pausa sem fim. É o único trabalho periódico do app.
- **Importação:** soma à lista atual, sem apagar nem duplicar entradas.
- **Interface:** Jetpack Compose, com tema claro e escuro. Vale o do aparelho ou o escolhido em Configurações. Quatro abas: Início (estado, pausa, rotinas e os 5 bloqueios mais recentes), Histórico, Liberados e Configurações. A tela Rotinas abre pelo Início ou por Configurações. No Início, rolar minimiza o estado em uma barra fixa. Cores e fonte são do app, sem seguir as do sistema. Um mascote mostra o estado: dorme com a proteção ativa, acorda na pausa e fora do horário, e se assusta sem proteção. A barra de navegação usa as cores dele, para o estado ser visto de qualquer aba. O estado aparece sempre também em texto. Liberar e remover um número e excluir uma ligação do histórico valem na hora e podem ser desfeitos no aviso que aparece.
- **Idiomas:** português, inglês e espanhol. Vale o idioma do aparelho ou o escolhido em Configurações, que é o mesmo das configurações do Android. Se o do aparelho for outro, o app fica em inglês. A tradução é só da interface: as regras de número continuam as do Brasil.
- **Armazenamento:** banco local para liberados, rotinas, histórico e ligações feitas; preferências locais para configurações e pausa. O backup automático do Android fica desligado.
- **Permissões:** notificações, pedida ao usuário antes de ativar a proteção, porque o Android retira a que ele mesmo concede ao filtro quando o app perde esse papel, e aviso de aparelho reiniciado, que o Android concede sozinho e mantém a verificação diária e a notificação de pausa. Opcional: registro de chamadas, para o nome e a cidade de quem liga. Sem permissão de internet.
- **Versões:** do Android 14 (API 34) em diante, compilando com a API 37 e seguindo as regras de comportamento do Android 16 (`targetSdk` 36).

## Validação

Sem testes automatizados por enquanto ([ADR 0004](adr/0004-sem-testes-automatizados.md)). Cada ticket é verificado manualmente no emulador, com ligações simuladas. A validação no S23 FE acontece ao final.

Pontos que só o aparelho real confirma:

- se o filtro da Samsung interfere no do app;
- se a linha fica ocupada enquanto uma ligação bloqueada chama, no modo deixar tocando;
- se ligações de números ocultos chegam ao app;
- se o app é informado quando o usuário liga para 190, 192 ou 193.

Números de emergência **nunca** devem ser discados como teste.

## Fora do escopo

- Ligações do WhatsApp e de outros apps de mensagem.
- SMS.
- Regras por chip, feriados e datas específicas.
- Listas públicas de spam e identificação de quem liga.
- Liberar quem insiste em ligar: discadores automáticos fazem isso.
- Tratar de forma especial chamadas com "Origem Verificada": telemarketing também pode ter o selo.
- Esconder as ligações bloqueadas do histórico do telefone, o que o Android não permite a apps comuns.
- Publicação na Play Store.
