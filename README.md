# Réplica: Jogo dos 7 Erros

Trabalho final da disciplina Desenvolvimento de Aplicações Mobile (PUC Goiás).

Aluno: Matheus Oliveira Mitter, matrícula 20251012001283.

Jogo Android feito em Java com layouts XML. O jogador compara uma imagem original com uma réplica
falsificada e precisa encontrar as 7 diferenças antes de o tempo acabar.

## Regras do jogo

- A tela mostra a imagem original em cima e a réplica embaixo. Tocar em uma diferença, em qualquer
  uma das imagens, marca o acerto nas duas.
- A cena tem 15 diferenças possíveis. Cada partida sorteia 7 delas, então a réplica muda a cada jogo.
- Cada acerto vale 100 pontos. Acertos seguidos, sem erro no meio, valem 25 pontos a mais cada um,
  até o limite de 200.
- Um toque errado não tira pontos, mas tira segundos do relógio e zera a sequência de acertos.
- A dica mostra uma diferença ainda não encontrada e custa 10 segundos.
- Ao encontrar as 7 diferenças, o jogador vence e ganha 10 pontos por segundo que sobrou, mais 300
  pontos se não errou nenhum toque.
- Se o relógio chegar a zero, a partida termina e os pontos feitos até ali são registrados.
- Sair no meio da partida pede confirmação. Uma partida abandonada não é registrada.

O nível de dificuldade é escolhido na tela inicial:

| Nível | Tempo | Pontos | Toque errado | Dicas |
|---|---|---|---|---|
| Visitante | 120 s | x1 | -3 s | 3 |
| Curador | 90 s | x1,5 | -5 s | 2 |
| Perito | 60 s | x2 | -8 s | 1 |

O nível também muda o sorteio: no Visitante saem mais diferenças fáceis de ver e no Perito, mais
diferenças sutis.

## Funcionalidades

- Tela inicial com o nome do jogo, o recorde do jogador, os botões Nova partida e Histórico de
  Jogadas, a escolha do nível e as últimas partidas jogadas.
- Perfil com apelido e foto, que pode vir da câmera, da galeria ou de um avatar pronto.
- Pontuação, tempo e diferenças encontradas atualizados durante a partida.
- Aviso visual e sonoro a cada acerto, erro ou dica.
- Alerta de fim de partida com a pontuação final, as opções Jogar novamente e Tela inicial, e a
  situação do envio ao WebService.
- Tela Histórico de Jogadas com as partidas registradas no WebService.
- Tela Chamadas HTTP, que mostra as requisições feitas e os JSON enviados e recebidos.

## Recorde local

O recorde fica salvo com SharedPreferences, na classe `util/Preferencias`. Ao fim de cada partida, a
pontuação é comparada com o recorde salvo e só substitui o valor se for maior. O recorde aparece na
tela inicial e continua salvo depois que o aplicativo é fechado. Ele não depende de internet.

## Integração com o WebService

O jogo usa o WebService disponibilizado pelo professor:

```
https://ferdinandizdoom.com/trabalho_final/api/jogadas.php
```

As requisições são feitas com `HttpURLConnection` em uma thread separada, para não travar a tela, e
os JSON são montados e lidos com `org.json`. Todas as partidas do jogo usam o grupo `replica-7erros`,
o que permite consultar apenas os registros deste jogo.

### Registro da partida (POST)

Ao fim de toda partida, vencida ou perdida, o aplicativo envia um POST com este JSON:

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

- `jogador`: apelido do jogador.
- `data`: data da partida.
- `pontuacao`: pontuação final.
- `duracao`: duração da partida em segundos.
- `novo_recorde`: indica se a partida bateu o recorde.

O servidor responde com o número do registro, e o alerta de fim mostra se o registro deu certo. O
WebService não guarda o campo `novo_recorde`, mas o aplicativo envia essa informação mesmo assim,
como pede o enunciado.

### Consulta das partidas (GET)

O Histórico de Jogadas faz três consultas:

- 10 partidas mais recentes: `?grupo=replica-7erros&limite=10`
- Top 10: `?grupo=replica-7erros&limite=500`
- Partidas do jogador: `?grupo=replica-7erros&jogador=APELIDO&limite=500`

O WebService devolve as partidas da mais recente para a mais antiga e não ordena por pontuação.
Por isso o Top 10 é montado no aplicativo, ordenando as partidas recebidas pela maior pontuação.

### Sem conexão

O jogo funciona sem internet. Se o envio falhar, a partida fica guardada no aparelho e é enviada na
próxima vez que a tela inicial ou o histórico forem abertos com conexão. O recorde local continua
sendo atualizado normalmente.

## Histórico de Jogadas

A tela usa RecyclerView e mostra as partidas recebidas do WebService em três abas: Recentes, Top 10
e Minhas. Cada partida mostra o jogador, a data, a pontuação e a duração. As três maiores pontuações
da lista aparecem destacadas em ouro, prata e bronze.

Quando não há partidas registradas, a tela mostra um aviso. Quando a consulta falha, mostra o erro e
um botão para tentar novamente.

## Como ver as chamadas HTTP

- No aplicativo: o ícone `<>` da tela inicial abre a tela Chamadas HTTP, com o método, o endereço, o
  código de resposta e os JSON de cada requisição.
- No Logcat do Android Studio: filtrar pela tag `ReplicaHTTP`.
- No código: `rede/ClienteHttp` faz as requisições e `rede/ServicoDeJogadas` monta e lê os JSON.

## Como executar

1. Abrir a pasta do projeto no Android Studio e aguardar a sincronização do Gradle.
2. Executar o módulo `app` em um emulador ou aparelho com Android 9 ou superior.
3. Para registrar e consultar partidas, o aparelho precisa de internet.

## Estrutura do código

O código fica em `app/src/main/java/com/aplicativosmoveis/replica`:

- Pasta principal: as telas (`MainActivity`, `JogoActivity`, `HistoricoActivity`, `ChamadasActivity`).
- `jogo`: regras da partida, sorteio das diferenças e exibição das imagens.
- `rede`: requisições HTTP e comunicação com o WebService.
- `adapter`: adapters das listas.
- `model`: classes de dados.
- `util`: recorde e perfil (SharedPreferences), ranking, sons, avatar e formatação.

As regras do jogo têm testes unitários em `app/src/test`.

## Créditos

- Fonte dos títulos: Gloock, licença SIL Open Font License (`licencas/Gloock-OFL.txt`).
- Ícones: Material Icons, licença Apache 2.0. A coroa e o ornamento dos títulos foram desenhados para o jogo.
- WebService: disponibilizado pelo professor da disciplina.
