# Réplica: Jogo dos 7 Erros

Trabalho final da disciplina Desenvolvimento de Aplicações Mobile (PUC Goiás).

Aluno: Matheus Oliveira Mitter, matrícula 20251012001283.

Jogo Android desenvolvido em Java com layouts XML. Usa SharedPreferences para guardar o recorde,
RecyclerView para listar as partidas e um WebService em JSON para registrar e consultar os resultados.

## Sobre o jogo

Um museu recebeu uma réplica falsificada de uma de suas obras, a cena "Sala 1962". O jogador
compara a imagem original com a réplica e precisa encontrar as 7 diferenças antes de o tempo acabar.
Quanto mais rápido e com menos erros, maior a pontuação.

## Como jogar

1. Na primeira abertura, o jogo pede um apelido e um avatar. É possível deixar para depois, mas o
   apelido é pedido antes da primeira partida, porque identifica o jogador no WebService.
2. Na tela inicial, escolha o nível de dificuldade e toque em Nova partida.
3. A imagem original aparece em cima e a réplica embaixo. Toque nos pontos em que as duas imagens
   são diferentes. O toque pode ser feito em qualquer uma das duas imagens.
4. Cada diferença encontrada fica marcada com um círculo nas duas imagens.
5. A partida termina quando as 7 diferenças são encontradas ou quando o tempo acaba.

## Regras e pontuação

### Acertos

- Cada acerto vale 100 pontos.
- Acertos seguidos, sem toque errado entre eles, valem 25 pontos a mais cada um, até o limite de
  200 pontos por acerto. Exemplo de sequência: 100, 125, 150, 175, 200, 200, 200.
- A sequência atual aparece na tela como "Sequência ×N".

### Toque errado

- Tocar em um ponto sem diferença não tira pontos, mas tira segundos do relógio (3, 5 ou 8,
  conforme o nível) e zera a sequência de acertos.
- O erro é mostrado com uma marca no local tocado, um aviso com os segundos perdidos, vibração e
  som.
- Tocar de novo em uma diferença já encontrada não conta como erro.

### Dica

- O botão Dica destaca, nas duas imagens, uma diferença ainda não encontrada.
- Cada dica custa 10 segundos. Para pontuar, o jogador ainda precisa tocar na diferença destacada.
- O número de dicas depende do nível, e a dica só pode ser usada se restarem mais de 10 segundos.

### Fim da partida

- Vitória: ao encontrar as 7 diferenças, o jogador ganha 10 pontos por segundo que sobrou no
  relógio e mais 300 pontos se não errou nenhum toque.
- Derrota: se o relógio chegar a zero, a partida termina, os pontos feitos até ali são mantidos e
  as diferenças que faltavam são mostradas nas imagens.
- Em qualquer dos dois casos, a partida é registrada no WebService.
- Desistência: o botão de fechar pede confirmação. A partida abandonada não é registrada.
- Se o aplicativo sair da tela durante a partida, o relógio para e volta a contar quando o jogador
  retorna.

### Níveis de dificuldade

| Nível | Tempo | Multiplicador de pontos | Toque errado | Dicas |
|---|---|---|---|---|
| Visitante | 120 s | x1 | -3 s | 3 |
| Curador | 90 s | x1,5 | -5 s | 2 |
| Perito | 60 s | x2 | -8 s | 1 |

- O multiplicador vale para todos os pontos da partida, inclusive os bônus de tempo e de partida
  sem erros.
- A cena tem 15 diferenças possíveis, cada uma classificada como fácil, média ou sutil. Cada
  partida sorteia 7 delas. No Visitante o sorteio favorece as fáceis, no Curador fica equilibrado e
  no Perito favorece as sutis.

## Telas do aplicativo

### Tela inicial

- Nome e identidade visual do jogo.
- Perfil do jogador no topo, com o avatar, o apelido e a posição no ranking do WebService (por
  exemplo, "Posição #2 de 5"). Tocar no perfil permite trocar o apelido ou o avatar.
- Cartão "Seu recorde", com a maior pontuação feita no aparelho, a data e o nível em que foi feita.
- Botão Meus recordes, que abre um alerta com o recorde do aparelho, as 3 melhores pontuações do
  jogador no WebService e as 3 vitórias mais rápidas feitas no aparelho.
- Faixa "Suas últimas partidas", com até 7 partidas do jogador registradas no WebService. Setas
  percorrem a faixa e o botão Ver todas abre o histórico na aba Minhas.
- Escolha do nível de dificuldade, com o resumo das regras do nível escolhido.
- Botões Nova partida e Histórico de Jogadas.
- Botão para ligar ou desligar o som e botão `<>`, que abre a tela Chamadas HTTP.

### Perfil

- Pede um apelido, obrigatório para jogar, e um avatar.
- O avatar pode ser uma foto tirada com a câmera, uma imagem da galeria ou um dos 8 avatares
  prontos.
- Avisa que o apelido é público e não deve ser o nome real. A foto fica guardada só no aparelho.

### Partida

- Placar com a pontuação, o tempo restante e as diferenças encontradas (por exemplo, 3/7),
  atualizados em tempo real.
- Barra que mostra quanto tempo ainda resta.
- Imagens identificadas como ORIGINAL e RÉPLICA.
- Avisos animados com os pontos ganhos em cada acerto e os segundos perdidos em cada erro ou dica.
- Botão Dica com a quantidade de dicas restantes.
- Efeitos sonoros para acerto, erro, dica, vitória e derrota.

### Alerta de fim de partida

Ao terminar, um AlertDialog mostra:

- O resultado: "Falsificação desmascarada!" na vitória ou "O falsário escapou" quando o tempo acaba.
- A pontuação final e, se for o caso, o aviso de novo recorde com o recorde anterior.
- Diferenças encontradas, tempo de jogo, toques errados e os bônus recebidos.
- A situação do registro no WebService: registrado com o número do registro, guardado para envio
  posterior (sem conexão) ou recusado pelo servidor, com o motivo.
- Os botões Jogar novamente e Tela inicial.

### Histórico de Jogadas

Tela com RecyclerView que mostra as partidas registradas no WebService, em três abas:

- Recentes: as 10 partidas mais recentes.
- Top 10: as 10 maiores pontuações. As três primeiras aparecem em um pódio.
- Minhas: as partidas do apelido do jogador.

Cada partida mostra o jogador, a data (com "hoje", "ontem" ou "há N dias"), a pontuação e a
duração. A partida do próprio jogador recebe a etiqueta "você". As três maiores pontuações da lista
exibida ficam destacadas em ouro, prata e bronze.

A tela também informa:

- Quando não há partidas: "Nenhuma partida registrada".
- Quando a consulta falha: o motivo da falha e o botão Tentar novamente.
- Quando há partidas guardadas no aparelho esperando envio.

O botão de atualizar, no topo, faz a consulta de novo.

### Chamadas HTTP

Lista as últimas 40 requisições feitas desde que o aplicativo foi aberto. Para cada uma mostra o
método (GET ou POST), o endereço, o código de resposta, o horário, o tempo de resposta, o JSON
enviado e o JSON recebido. A lista pode ser limpa pelo botão da lixeira.

## Recorde local (SharedPreferences)

O aplicativo usa SharedPreferences, na classe `util/Preferencias`, arquivo `replica_preferencias`.

- Ao fim de cada partida, a pontuação é comparada com o recorde salvo. O recorde só é substituído
  quando a nova pontuação é maior.
- Junto com o recorde ficam a data e o nível em que ele foi feito.
- O recorde aparece na tela inicial e continua salvo depois que o aplicativo é fechado.
- O recorde não depende de internet.

No mesmo arquivo ficam o perfil, o nível escolhido, a opção de som, as vitórias usadas em Meus
recordes e as partidas que ainda aguardam envio ao WebService.

## Integração com o WebService

O jogo usa o WebService disponibilizado pelo professor:

```
https://ferdinandizdoom.com/trabalho_final/api/jogadas.php
```

- As requisições são feitas com `HttpURLConnection`, em uma thread separada para não travar a tela.
  O resultado volta para a tela principal por um `Handler`.
- Os JSON são montados e lidos com `org.json`.
- Cada requisição tem tempo limite de 10 segundos.
- Todas as partidas do jogo usam o grupo `replica-7erros`, o que permite consultar apenas os
  registros deste jogo.

### Registro da partida (POST)

Ao fim de toda partida, vencida ou perdida, o aplicativo envia um POST com o cabeçalho
`Content-Type: application/json` e este corpo:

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
- `grupo`: identificação do jogo no WebService.
- `data`: data da partida, no formato aaaa-mm-dd.
- `pontuacao`: pontuação final.
- `duracao`: duração da partida em segundos.
- `novo_recorde`: indica se a partida bateu o recorde do aparelho.

Quando o registro é aceito, o servidor responde HTTP 201 com o número do registro:

```json
{"sucesso": true, "mensagem": "Partida cadastrada.", "id": 53}
```

Quando o servidor recusa os dados, ele responde com erro (por exemplo, HTTP 422) e uma mensagem,
que aparece no alerta de fim de partida.

O WebService não tem um campo para novo recorde: ele aceita `novo_recorde` mas não guarda esse
valor. O aplicativo envia a informação mesmo assim, como pede o enunciado.

### Consulta das partidas (GET)

| Onde é usada | Requisição |
|---|---|
| Aba Recentes | `?grupo=replica-7erros&limite=10` |
| Aba Top 10, posição no ranking, faixa de partidas e Meus recordes | `?grupo=replica-7erros&limite=500` |
| Aba Minhas | `?grupo=replica-7erros&jogador=APELIDO&limite=500` |

Exemplo de resposta:

```json
{
  "sucesso": true,
  "jogadas": [
    {"id": 44, "jogador": "Teste 01", "grupo": "replica-7erros",
     "data": "2026-12-06", "pontuacao": 525, "duracao": 72}
  ]
}
```

O WebService devolve as partidas da mais recente para a mais antiga e não ordena por pontuação.
Por isso o aplicativo faz a ordenação:

- Top 10: maior pontuação primeiro. Em caso de empate, vem antes a partida mais curta.
- Posição no ranking: considera a melhor partida de cada jogador.

### Sem conexão

O jogo funciona sem internet.

- Toda partida terminada entra em uma fila guardada no aparelho e só sai dela quando o servidor
  confirma o registro.
- Sem conexão, o alerta de fim avisa que a partida ficou guardada. Ela é enviada na próxima vez que
  a tela inicial ou o histórico forem abertos com internet.
- O recorde local continua sendo atualizado normalmente.
- As consultas que falham mostram um aviso na tela, sem fechar o aplicativo.

## Como ver as chamadas HTTP e os JSON

- No aplicativo: o botão `<>` da tela inicial abre a tela Chamadas HTTP.
- No Logcat do Android Studio: filtrar pela tag `ReplicaHTTP`. Lá aparecem o método, o endereço, o
  código de resposta e os JSON completos.
- No código: `rede/ClienteHttp` faz as requisições e `rede/ServicoDeJogadas` monta o JSON do POST e
  lê o JSON do GET.

## Como executar

1. Abrir a pasta do projeto no Android Studio e aguardar a sincronização do Gradle.
2. Executar o módulo `app` em um emulador ou aparelho com Android 9 ou superior.
3. Para registrar e consultar partidas, o aparelho precisa de internet. Sem internet o jogo funciona,
   mas o histórico mostra o aviso de falha.

## Estrutura do código

O código fica em `app/src/main/java/com/aplicativosmoveis/replica`:

- Pasta principal: as telas `MainActivity` (inicial), `JogoActivity` (partida), `HistoricoActivity`
  (Histórico de Jogadas) e `ChamadasActivity` (Chamadas HTTP).
- `jogo`: regras e pontuação (`Partida`), sorteio das diferenças (`Sorteio`), leitura da cena
  (`RepositorioDeCenas`) e exibição das imagens com os toques (`QuadroView`).
- `rede`: requisições HTTP (`ClienteHttp`), comunicação com o WebService (`ServicoDeJogadas`), fila
  de envio (`FilaDeEnvio`) e registro das chamadas (`RegistroHttp`).
- `adapter`: adapters e ViewHolders das listas.
- `model`: classes de dados, como `Jogada` e `Dificuldade`.
- `util`: recorde e perfil (`Preferencias`), ranking (`Ranking`), sons, avatar e formatação.

A cena fica em `app/src/main/assets/cenas`: uma imagem base, um recorte para cada diferença e o
arquivo `cenas.json` com a posição de cada uma. A réplica é montada no aparelho, colando sobre a
imagem base os recortes das diferenças sorteadas.

As regras do jogo, o sorteio, o ranking e a formatação têm testes unitários em `app/src/test`.

## Créditos

- Fonte dos títulos: Gloock, licença SIL Open Font License (`licencas/Gloock-OFL.txt`).
- Ícones: Material Icons, licença Apache 2.0. A coroa e o ornamento dos títulos foram desenhados
  para o jogo.
- WebService: disponibilizado pelo professor da disciplina.
