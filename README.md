# Réplica — Jogo dos 7 Erros

Trabalho final da disciplina de Desenvolvimento de Aplicações Mobile (PUC Goiás):
um jogo Android em **Java** e **layouts XML**, com recorde local em **SharedPreferences**,
histórico em **RecyclerView** e integração real com um **WebService** em JSON.

**Aluno:** Matheus Oliveira Mitter — matrícula 20251012001283

No jogo, um museu recebeu uma réplica falsificada da cena "Sala 1962". O jogador compara o original
com a réplica e precisa achar as **7 diferenças** antes de o relógio zerar.

## Regras do jogo

- A tela mostra o **original** em cima e a **réplica** embaixo. Tocar em uma diferença, em qualquer
  das duas imagens, marca o acerto nas duas.
- A cena tem 15 diferenças possíveis e cada partida sorteia 7 delas, então a mesma imagem rende
  jogos diferentes.
- **Acerto:** 100 pontos, mais 25 por acerto seguido sem errar, até o teto de 200 por acerto.
- **Toque errado:** não tira pontos. Tira segundos do relógio e zera a sequência.
- **Dica:** mostra uma diferença ainda não encontrada e custa 10 segundos.
- **Vitória** (achou as 7): 10 pontos por segundo que sobrou e mais 300 se não houve nenhum toque errado.
- **Derrota:** o relógio zerou. Os pontos feitos até ali valem e são registrados.
- **Desistência:** sair no meio da partida pede confirmação e não registra nada.

O nível de dificuldade muda o tempo, o valor dos pontos, a punição e as dicas:

| Nível | Relógio | Pontos | Toque errado | Dicas | Diferenças sorteadas |
|---|---|---|---|---|---|
| Visitante | 120 s | ×1 | −3 s | 3 | mais chance das fáceis de ver |
| Curador | 90 s | ×1,5 | −5 s | 2 | equilibradas |
| Perito | 60 s | ×2 | −8 s | 1 | mais chance das sutis |

## Principais funcionalidades

**Tela inicial**

- Nome e identidade do jogo, botão **Nova partida** e botão **Histórico de Jogadas**.
- **Recorde do jogador** em destaque, com a data e o nível em que foi feito.
- Perfil com apelido e avatar (foto da câmera, imagem da galeria ou um avatar pronto) e a posição
  do jogador no ranking do WebService.
- Faixa com as últimas partidas do jogador e o alerta "Meus recordes".
- Escolha do nível de dificuldade e botão de som.

**Partida**

- Pontuação, relógio e contagem de diferenças atualizados em tempo real.
- Retorno visual e sonoro a cada ação: marcação do acerto, aviso dos pontos ganhos, aviso dos
  segundos perdidos, dica destacada.
- Ao terminar, um **AlertDialog** mostra a pontuação final, o detalhamento dos bônus, se houve novo
  recorde e as opções **Jogar novamente** e **Tela inicial**. Outro AlertDialog confirma a desistência.

**Histórico de Jogadas** (RecyclerView, alimentado só pelo WebService)

- Aba **Recentes**: as 10 partidas mais recentes.
- Aba **Top 10**: as 10 maiores pontuações, com pódio.
- Aba **Minhas**: as partidas do apelido do jogador.
- Cada linha mostra jogador, data, pontuação e duração. As **três maiores pontuações** entre os
  resultados exibidos ganham destaque em ouro, prata e bronze.
- Avisos próprios para lista vazia e para falha na consulta, com o botão "Tentar novamente".

**Extras**

- Efeitos sonoros (acerto, erro, dica, vitória e derrota), animações e três níveis de dificuldade.
- Foto de perfil pela câmera do aparelho.
- Tela **Chamadas HTTP**, que mostra cada requisição feita e os JSON enviados e recebidos.

## Recorde local (SharedPreferences)

A classe [`util/Preferencias`](app/src/main/java/com/aplicativosmoveis/replica/util/Preferencias.java)
guarda o recorde no arquivo `replica_preferencias`. O valor só é regravado quando a pontuação de uma
partida supera a anterior, aparece na tela inicial e continua lá depois de fechar o aplicativo. O
recorde é do aparelho e não depende de internet.

## Integração com o WebService

O app usa o WebService disponibilizado pelo professor, sem biblioteca externa: as requisições são
feitas com `HttpURLConnection` e os JSON são montados e lidos com `org.json`.

- Endereço: `https://ferdinandizdoom.com/trabalho_final/api/jogadas.php`
- Grupo do jogo (filtro dos registros): `replica-7erros`

### POST — registrar a partida

Enviado ao fim de toda partida, vencida ou perdida, com o cabeçalho `Content-Type: application/json`:

```json
{
  "jogador": "Detetive",
  "grupo": "replica-7erros",
  "data": "2026-12-07",
  "pontuacao": 1240,
  "duracao": 58,
  "novo_recorde": true
}
```

Resposta esperada: HTTP 201 com `{"sucesso":true,"mensagem":"Partida cadastrada.","id":53}`.

| Dado pedido no enunciado | Campo |
|---|---|
| Identificação ou apelido do jogador | `jogador` |
| Data da partida | `data` (`aaaa-mm-dd`) |
| Pontuação obtida | `pontuacao` |
| Duração da partida | `duracao` (segundos de jogo) |
| Indicação de novo recorde | `novo_recorde` (verdadeiro ou falso) |

**Sobre `novo_recorde`:** o WebService do professor não tem esse campo. O app envia a indicação
mesmo assim, como pede o enunciado; o servidor aceita a requisição e não guarda o valor.

### GET — consultar as partidas

| Uso no app | Requisição |
|---|---|
| Aba "Recentes" | `?grupo=replica-7erros&limite=10` |
| Aba "Top 10", pódio e posição do jogador | `?grupo=replica-7erros&limite=500` |
| Aba "Minhas" | `?grupo=replica-7erros&jogador=APELIDO&limite=500` |

O serviço devolve as partidas da mais recente para a mais antiga e não ordena por pontuação. Por
isso o Top 10 é calculado no app, sobre a resposta do servidor
([`util/Ranking`](app/src/main/java/com/aplicativosmoveis/replica/util/Ranking.java)): maior
pontuação primeiro; no empate, a partida mais curta.

### Sem conexão

O jogo não depende da rede. Toda partida terminada entra em uma fila guardada no aparelho
([`rede/FilaDeEnvio`](app/src/main/java/com/aplicativosmoveis/replica/rede/FilaDeEnvio.java)) e só
sai dela quando o servidor confirma o cadastro. Sem internet, a partida termina normalmente, o
recorde local é gravado e o envio acontece na próxima vez que a tela inicial ou o histórico forem
abertos. No histórico, a falha de consulta aparece como aviso.

### Como ver as chamadas HTTP e os JSON

1. **No próprio app:** toque no ícone `<>` da tela inicial. A tela "Chamadas HTTP" lista cada
   requisição com método, endereço, código de resposta, tempo, JSON enviado e JSON recebido.
2. **No Logcat do Android Studio:** filtre pela etiqueta `ReplicaHTTP`.
3. **No código:**
   - [`rede/ClienteHttp`](app/src/main/java/com/aplicativosmoveis/replica/rede/ClienteHttp.java) — abre a
     conexão, envia e lê a resposta, fora da thread da tela.
   - [`rede/ServicoDeJogadas`](app/src/main/java/com/aplicativosmoveis/replica/rede/ServicoDeJogadas.java) —
     endereço, JSON do POST e leitura do JSON do GET.
   - [`rede/RegistroHttp`](app/src/main/java/com/aplicativosmoveis/replica/rede/RegistroHttp.java) —
     guarda as chamadas para a tela e para o Logcat.

## Onde está cada requisito

| Requisito do enunciado | Onde ver | Código |
|---|---|---|
| Tela inicial com nome, nova partida, histórico e recorde | Tela inicial | `MainActivity`, `activity_main.xml` |
| Pontuação em tempo real, tempo limite, retorno visual | Partida | `JogoActivity`, `jogo/Partida`, `jogo/QuadroView` |
| Recorde em SharedPreferences | Cartão "Seu recorde" | `util/Preferencias` |
| AlertDialog de encerramento e de desistência | Fim da partida; botão de sair | `JogoActivity`, `dialog_fim.xml` |
| POST ao finalizar a partida | Aviso no alerta de fim; tela "Chamadas HTTP" | `rede/ServicoDeJogadas`, `rede/FilaDeEnvio` |
| GET das partidas | Histórico de Jogadas | `rede/ServicoDeJogadas` |
| Histórico com RecyclerView, 10 recentes, Top 10, destaque das 3 maiores | Histórico de Jogadas | `HistoricoActivity`, `adapter/JogadaAdapter`, `util/Ranking` |
| Aviso de lista vazia e de falha | Histórico sem registros ou sem internet | `HistoricoActivity` |
| Funcionar sem conexão, preservando o recorde | Jogar com a rede desligada | `rede/FilaDeEnvio`, `util/Preferencias` |
| Identificar as chamadas HTTP e os JSON | Tela "Chamadas HTTP"; Logcat `ReplicaHTTP` | `ChamadasActivity`, `rede/RegistroHttp` |

## Como executar

1. Abra a pasta do projeto no **Android Studio** e aguarde a sincronização do Gradle.
2. Rode o módulo `app` em um emulador ou aparelho com **Android 9 (API 28) ou mais novo**.
3. O aparelho precisa de internet para registrar e consultar partidas; o jogo em si funciona sem ela.

Pela linha de comando, na raiz do projeto: `./gradlew assembleDebug` gera o APK em
`app/build/outputs/apk/debug/`, e `./gradlew testDebugUnitTest` roda os 45 testes unitários.

Configuração de build: Android Gradle Plugin 9.3.3, `compileSdk` 36.1, `targetSdk` 36, `minSdk` 28, Java 11.
Dependências: AppCompat, Material Components, ConstraintLayout e Activity. Nenhuma biblioteca de
rede, de JSON ou de jogos.

## Organização do código

Pacote `com.aplicativosmoveis.replica`, em `app/src/main/java`:

| Pacote | Conteúdo |
|---|---|
| (raiz) | As quatro telas: `MainActivity`, `JogoActivity`, `HistoricoActivity`, `ChamadasActivity` |
| `jogo` | Regras da partida (`Partida`), sorteio das diferenças (`Sorteio`), leitura das cenas (`RepositorioDeCenas`) e a View das imagens (`QuadroView`) |
| `rede` | Requisições HTTP, JSON do serviço, registro das chamadas e fila de envio |
| `adapter` | Adapters e ViewHolders dos RecyclerView |
| `model` | Dados: `Jogada`, `Cena`, `Diferenca`, `Dificuldade`, `Vitoria`, `ChamadaHttp` |
| `util` | Preferências, ranking, formatação, sons, avatar e ajustes de tela |

As regras do jogo ficam em classes sem nada de tela, o que permite testá-las com JUnit
(`app/src/test`): pontuação, sequência, punição, dica, bônus, sorteio e ordenação do ranking.

A cena fica em `app/src/main/assets/cenas`: uma imagem base e um recorte para cada uma das 15
diferenças, descritos em `cenas.json`. A réplica é montada no aparelho, colando sobre a base os
recortes das diferenças sorteadas.

## Decisões e limites

- **Apelido, e não login.** O WebService é público e compartilhado pela turma; o app pede só um
  apelido e avisa para não usar o nome real. A foto do perfil fica apenas no aparelho.
- **Data sem hora.** O serviço guarda só o dia, então as listas mostram há quantos dias foi a partida
  ("hoje", "ontem", "há 3 dias") e a data, sem horário.
- **Recorde por aparelho.** O recorde vem do SharedPreferences, como pede o enunciado, e não do apelido.
- **Tela em pé.** O jogo trava a orientação em retrato para as duas imagens caberem empilhadas.

## Créditos e licenças

- Fonte dos títulos: **Gloock**, de The Gloock Project Authors, sob a SIL Open Font License 1.1
  (texto em [`licencas/Gloock-OFL.txt`](licencas/Gloock-OFL.txt)).
- Ícones de interface: Material Icons, do Google, sob a licença Apache 2.0. A coroa e o filete dos
  títulos foram desenhados para o jogo.
- Ilustração da cena: desenhada para o jogo ([`tools/cenas/sala.svg`](tools/cenas/sala.svg)) e
  convertida nas imagens do app por [`tools/gerar_cenas.py`](tools/gerar_cenas.py).
- Efeitos sonoros: gerados por [`tools/gerar_sons.py`](tools/gerar_sons.py), sem material de terceiros.
- WebService: disponibilizado pelo professor da disciplina.
