package com.aplicativosmoveis.replica;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.aplicativosmoveis.replica.databinding.ActivityJogoBinding;
import com.aplicativosmoveis.replica.databinding.DialogFimBinding;
import com.aplicativosmoveis.replica.jogo.Partida;
import com.aplicativosmoveis.replica.jogo.QuadroView;
import com.aplicativosmoveis.replica.jogo.RepositorioDeCenas;
import com.aplicativosmoveis.replica.jogo.Sorteio;
import com.aplicativosmoveis.replica.model.Cena;
import com.aplicativosmoveis.replica.model.Diferenca;
import com.aplicativosmoveis.replica.model.Dificuldade;
import com.aplicativosmoveis.replica.model.Vitoria;
import com.aplicativosmoveis.replica.rede.FilaDeEnvio;
import com.aplicativosmoveis.replica.rede.ServicoDeJogadas;
import com.aplicativosmoveis.replica.util.Alertas;
import com.aplicativosmoveis.replica.util.Formatador;
import com.aplicativosmoveis.replica.util.Metal;
import com.aplicativosmoveis.replica.util.Preferencias;
import com.aplicativosmoveis.replica.util.Sons;
import com.aplicativosmoveis.replica.util.Tela;

import org.json.JSONException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Tela da partida: a imagem original em cima, a réplica embaixo e o placar no topo.
 *
 * As regras ficam na classe Partida. Esta tela cuida do que é visual e do que é do Android:
 * recebe os toques, faz o relógio andar, mostra as marcações e os alertas e, quando a partida
 * termina, grava o recorde com SharedPreferences e envia o resultado ao WebService.
 */
public class JogoActivity extends AppCompatActivity {

    public static final String EXTRA_DIFICULDADE = "com.aplicativosmoveis.replica.DIFICULDADE";

    private static final long INTERVALO_DO_RELOGIO_MS = 100;
    private static final long TEMPO_CRITICO_MS = 10_000;
    private static final long ESPERA_ANTES_DO_RESULTADO_MS = 1200;
    private static final long DURACAO_DO_AVISO_MS = 700;

    /** Enquanto o WebService não responde; depois vale uma das situações de FilaDeEnvio. */
    private static final int ENVIO_EM_ANDAMENTO = 0;

    // Nomes usados para guardar a partida quando o Android precisa recriar a tela.
    private static final String ESTADO_ENCERRADA = "encerrada";
    private static final String ESTADO_CENA = "cena";
    private static final String ESTADO_DIFERENCAS = "diferencas";
    private static final String ESTADO_ENCONTRADAS = "encontradas";
    private static final String ESTADO_PONTUACAO = "pontuacao";
    private static final String ESTADO_SEQUENCIA = "sequencia";
    private static final String ESTADO_MAIOR_SEQUENCIA = "maior_sequencia";
    private static final String ESTADO_ERROS = "erros";
    private static final String ESTADO_DICAS = "dicas";
    private static final String ESTADO_TEMPO_RESTANTE = "tempo_restante";
    private static final String ESTADO_TEMPO_JOGADO = "tempo_jogado";

    private ActivityJogoBinding binding;
    private Preferencias preferencias;
    private RepositorioDeCenas repositorio;
    private Sons sons;

    private final Handler relogio = new Handler(Looper.getMainLooper());
    private final Random acaso = new Random();

    private Dificuldade dificuldade;
    private Cena cena;
    private Partida partida;

    private boolean telaVisivel;
    private boolean relogioLigado;
    private boolean desistenciaAberta;
    private boolean fimTratado;
    private boolean tempoCriticoNaTela;
    private long ultimoTique;
    private int pontosNaTela;
    private ValueAnimator contagemDosPontos;

    private AlertDialog alertaDeFim;
    private DialogFimBinding camposDoFim;
    private int situacaoDoEnvio;
    private int idNoServidor;
    private String motivoDaRecusa;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Tela.ocuparTelaInteira(this);
        binding = ActivityJogoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Tela.afastarDasBarras(binding.getRoot());

        preferencias = new Preferencias(this);
        repositorio = new RepositorioDeCenas(this);
        sons = new Sons(this);
        dificuldade = Dificuldade.deTexto(getIntent().getStringExtra(EXTRA_DIFICULDADE));

        configurarAcoes();
        mostrarSom();

        if (savedInstanceState == null) {
            novaPartida();
        } else if (savedInstanceState.getBoolean(ESTADO_ENCERRADA)) {
            // A partida já tinha terminado e sido registrada quando a tela foi recriada.
            finish();
        } else {
            restaurarPartida(savedInstanceState);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        telaVisivel = true;
        if (!desistenciaAberta) {
            ligarRelogio();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Sair do app pausa a partida: o relógio só anda com a tela na frente.
        telaVisivel = false;
        pararRelogio();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        relogio.removeCallbacksAndMessages(null);
        if (contagemDosPontos != null) {
            contagemDosPontos.cancel();
        }
        if (alertaDeFim != null && alertaDeFim.isShowing()) {
            alertaDeFim.dismiss();
        }
        sons.liberar();
    }

    private void configurarAcoes() {
        binding.quadroOriginal.setRotulo(getString(R.string.rotulo_original));
        binding.quadroReplica.setRotulo(getString(R.string.rotulo_replica));
        // As duas imagens ficam juntas no meio da tela: a de cima encosta embaixo e a de baixo, em cima.
        binding.quadroOriginal.setEncosto(QuadroView.EMBAIXO);
        binding.quadroReplica.setEncosto(QuadroView.EM_CIMA);
        // O toque vale nas duas imagens.
        binding.quadroOriginal.setAoTocar(this::aoTocarNaImagem);
        binding.quadroReplica.setAoTocar(this::aoTocarNaImagem);

        binding.buttonDica.setOnClickListener(view -> usarDica());
        binding.buttonDesistir.setOnClickListener(view -> confirmarDesistencia());
        binding.buttonSom.setOnClickListener(view -> {
            preferencias.salvarSomAtivo(!preferencias.isSomAtivo());
            mostrarSom();
        });

        // O botão "voltar" do aparelho também pede confirmação antes de abandonar a partida.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmarDesistencia();
            }
        });
    }

    // ----- Início da partida -----

    private void novaPartida() {
        try {
            cena = repositorio.sortear(preferencias.getUltimaCena(), acaso);
            List<Diferenca> sorteadas = Sorteio.sortear(cena.getDiferencas(), dificuldade,
                    Partida.TOTAL_DE_DIFERENCAS, acaso);
            prepararPartida(sorteadas);
        } catch (IOException | JSONException erro) {
            avisarFalhaNasImagens();
            return;
        }
        preferencias.salvarUltimaCena(cena.getId());
        // As imagens surgem aos poucos no começo de cada partida.
        binding.quadroOriginal.startAnimation(AnimationUtils.loadAnimation(this, R.anim.aparecer));
        binding.quadroReplica.startAnimation(AnimationUtils.loadAnimation(this, R.anim.aparecer));
    }

    /** Carrega as imagens da cena, monta a réplica com as diferenças escolhidas e zera a tela. */
    private void prepararPartida(List<Diferenca> diferencas) throws IOException {
        Bitmap original = repositorio.abrirOriginal(cena);
        Bitmap replica = repositorio.montarReplica(original, diferencas);
        partida = new Partida(dificuldade, diferencas);

        binding.quadroOriginal.limparMarcas();
        binding.quadroReplica.limparMarcas();
        binding.quadroOriginal.setImagem(original);
        binding.quadroReplica.setImagem(replica);
        binding.quadroOriginal.setEnabled(true);
        binding.quadroReplica.setEnabled(true);

        binding.textCena.setText(cena.getTitulo());
        binding.textNivel.setText(getString(R.string.nivel_formatado, getString(dificuldade.getNome())));

        fimTratado = false;
        camposDoFim = null;
        pontosNaTela = 0;
        binding.textPontos.setText(Formatador.pontos(0));
        atualizarPlacar(false);
        atualizarRelogio();
    }

    private void avisarFalhaNasImagens() {
        Toast.makeText(this, R.string.erro_cenas, Toast.LENGTH_LONG).show();
        finish();
    }

    // ----- Relógio -----

    /** A cada décimo de segundo desconta o tempo que passou e confere se a partida acabou. */
    private final Runnable tique = new Runnable() {
        @Override
        public void run() {
            long agora = SystemClock.elapsedRealtime();
            partida.avancarTempo(agora - ultimoTique);
            ultimoTique = agora;
            atualizarRelogio();
            if (partida.isEncerrada()) {
                tratarFimDaPartida();
            } else {
                relogio.postDelayed(this, INTERVALO_DO_RELOGIO_MS);
            }
        }
    };

    private void ligarRelogio() {
        if (relogioLigado || !telaVisivel || partida == null || partida.isEncerrada()) {
            return;
        }
        relogioLigado = true;
        ultimoTique = SystemClock.elapsedRealtime();
        relogio.postDelayed(tique, INTERVALO_DO_RELOGIO_MS);
    }

    private void pararRelogio() {
        relogioLigado = false;
        relogio.removeCallbacks(tique);
    }

    // ----- Jogadas -----

    private void aoTocarNaImagem(QuadroView quadro, float xImagem, float yImagem) {
        if (partida == null || !relogioLigado) {
            return;
        }
        Partida.Toque toque = partida.tocar(xImagem, yImagem);

        if (toque == Partida.Toque.ACERTO) {
            Diferenca encontrada = partida.getUltimaEncontrada();
            binding.quadroOriginal.marcarAcerto(encontrada, true);
            binding.quadroReplica.marcarAcerto(encontrada, true);
            sons.tocar(Sons.ACERTO);
            mostrarAviso(binding.textGanho,
                    getString(R.string.ganho, Formatador.pontos(partida.getPontosDoUltimoAcerto())));
            binding.textPontos.startAnimation(AnimationUtils.loadAnimation(this, R.anim.pulsar));
            atualizarPlacar(true);
        } else if (toque == Partida.Toque.ERRO) {
            quadro.marcarErro(xImagem, yImagem);
            quadro.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            sons.tocar(Sons.ERRO);
            mostrarPerdaDeTempo(dificuldade.getPenalidadeSegundos());
            atualizarPlacar(false);
            atualizarRelogio();
        }

        if (partida.isEncerrada()) {
            tratarFimDaPartida();
        }
    }

    private void usarDica() {
        if (partida == null || !relogioLigado) {
            return;
        }
        Diferenca dica = partida.usarDica();
        if (dica == null) {
            return;
        }
        binding.quadroOriginal.mostrarDica(dica);
        binding.quadroReplica.mostrarDica(dica);
        sons.tocar(Sons.DICA);
        mostrarPerdaDeTempo((int) (Partida.CUSTO_DA_DICA_MS / 1000));
        atualizarRelogio();
        atualizarBotaoDeDica();
    }

    // ----- Placar -----

    private void atualizarPlacar(boolean animarPontos) {
        mostrarPontos(partida.getPontuacao(), animarPontos);
        binding.textEncontradas.setText(getString(R.string.contagem_diferencas,
                partida.getQuantidadeEncontrada(), partida.getDiferencas().size()));

        if (partida.getSequencia() >= 2) {
            binding.textSequencia.setText(getString(R.string.sequencia, partida.getSequencia()));
            binding.textSequencia.setVisibility(View.VISIBLE);
            binding.textSequencia.startAnimation(AnimationUtils.loadAnimation(this, R.anim.pulsar));
        } else {
            binding.textSequencia.setVisibility(View.INVISIBLE);
        }
        atualizarBotaoDeDica();
    }

    /** Os pontos sobem contando até o novo valor, em vez de trocar de uma vez. */
    private void mostrarPontos(int pontuacao, boolean animar) {
        if (contagemDosPontos != null) {
            contagemDosPontos.cancel();
        }
        if (!animar || pontuacao == pontosNaTela) {
            pontosNaTela = pontuacao;
            binding.textPontos.setText(Formatador.pontos(pontuacao));
            return;
        }
        contagemDosPontos = ValueAnimator.ofInt(pontosNaTela, pontuacao);
        contagemDosPontos.setDuration(400);
        contagemDosPontos.addUpdateListener(animacao -> {
            pontosNaTela = (int) animacao.getAnimatedValue();
            binding.textPontos.setText(Formatador.pontos(pontosNaTela));
        });
        contagemDosPontos.start();
    }

    private void atualizarRelogio() {
        long restante = partida.getTempoRestanteMs();
        long total = dificuldade.getTempoSegundos() * 1000L;
        binding.textTempo.setText(Formatador.relogio(restante));
        binding.progressTempo.setProgressCompat((int) (1000 * restante / total), false);

        // Nos últimos 10 segundos o relógio fica vermelho.
        boolean critico = restante <= TEMPO_CRITICO_MS;
        if (critico != tempoCriticoNaTela) {
            tempoCriticoNaTela = critico;
            binding.textTempo.setTextColor(ContextCompat.getColor(this,
                    critico ? R.color.vermelhao_texto : R.color.texto));
            binding.progressTempo.setIndicatorColor(ContextCompat.getColor(this,
                    critico ? R.color.vermelhao_texto : R.color.ouro));
        }
        // A dica deixa de valer quando sobra menos tempo do que ela custa.
        if (binding.buttonDica.isEnabled() != partida.podeUsarDica()) {
            atualizarBotaoDeDica();
        }
    }

    private void atualizarBotaoDeDica() {
        int dicas = partida.getDicasRestantes();
        binding.buttonDica.setText(dicas > 0
                ? getString(R.string.botao_dica, dicas)
                : getString(R.string.botao_dica_esgotada));
        binding.buttonDica.setEnabled(partida.podeUsarDica());
    }

    private void mostrarPerdaDeTempo(int segundos) {
        mostrarAviso(binding.textPenalidade, getString(R.string.penalidade, segundos));
        binding.textTempo.startAnimation(AnimationUtils.loadAnimation(this, R.anim.tremer));
    }

    /** Mostra um aviso curto ao lado do placar ("+125" ou "−5 s") que sobe e some. */
    private void mostrarAviso(TextView aviso, String texto) {
        // A tag da view guarda a saída que ainda está agendada, para um aviso novo cancelar a anterior.
        Runnable saidaAnterior = (Runnable) aviso.getTag();
        if (saidaAnterior != null) {
            aviso.removeCallbacks(saidaAnterior);
        }
        aviso.animate().cancel();
        aviso.setText(texto);
        aviso.setAlpha(1f);
        aviso.setTranslationY(0f);

        // A espera é do postDelayed, e não da animação: assim o aviso fica visível por um instante
        // mesmo em aparelhos com as animações desligadas, onde toda animação termina na hora.
        Runnable saida = () -> aviso.animate()
                .alpha(0f)
                .translationY(-8 * getResources().getDisplayMetrics().density)
                .setDuration(450)
                .start();
        aviso.setTag(saida);
        aviso.postDelayed(saida, DURACAO_DO_AVISO_MS);
    }

    private void mostrarSom() {
        boolean ativo = preferencias.isSomAtivo();
        binding.buttonSom.setIconResource(ativo ? R.drawable.ic_som_ligado : R.drawable.ic_som_desligado);
        binding.buttonSom.setContentDescription(getString(
                ativo ? R.string.descricao_som_ligado : R.string.descricao_som_desligado));
    }

    // ----- Fim da partida -----

    private void tratarFimDaPartida() {
        if (fimTratado) {
            return;
        }
        fimTratado = true;
        pararRelogio();
        binding.quadroOriginal.setEnabled(false);
        binding.quadroReplica.setEnabled(false);
        atualizarPlacar(true);
        atualizarRelogio();

        // Mostra onde estavam as diferenças que ficaram faltando.
        for (Diferenca diferenca : partida.getDiferencas()) {
            if (!partida.foiEncontrada(diferenca)) {
                binding.quadroOriginal.revelar(diferenca);
                binding.quadroReplica.revelar(diferenca);
            }
        }
        sons.tocar(partida.isVitoria() ? Sons.VITORIA : Sons.DERROTA);

        // Recorde local: só é regravado quando a pontuação supera a anterior.
        int pontuacao = partida.getPontuacao();
        String hoje = Formatador.dataDeHoje();
        int recordeAnterior = preferencias.getRecorde();
        boolean novoRecorde = preferencias.registrarPontuacao(pontuacao, hoje, dificuldade);
        if (partida.isVitoria()) {
            // O WebService não guarda se a partida foi vencida: a vitória fica anotada no aparelho
            // para a lista "Vitórias mais rápidas" da tela inicial.
            preferencias.adicionarVitoria(new Vitoria(preferencias.getApelido(), hoje, pontuacao,
                    partida.getDuracaoSegundos(), dificuldade));
        }

        // Registro no WebService (POST). Sem conexão, a partida fica na fila e o jogo segue normalmente.
        String corpo = ServicoDeJogadas.montarCorpo(preferencias.getApelido(), hoje, pontuacao,
                partida.getDuracaoSegundos(), novoRecorde);
        situacaoDoEnvio = ENVIO_EM_ANDAMENTO;
        FilaDeEnvio.registrar(this, corpo, (situacao, id, motivo) -> {
            situacaoDoEnvio = situacao;
            idNoServidor = id;
            motivoDaRecusa = motivo;
            mostrarSituacaoDoEnvio();
        });

        // Uma pausa curta antes do alerta, para o jogador ver a última marcação.
        relogio.postDelayed(() -> mostrarAlertaDeFim(novoRecorde, recordeAnterior),
                ESPERA_ANTES_DO_RESULTADO_MS);
    }

    /**
     * AlertDialog de encerramento: pontuação final e as opções de jogar de novo ou voltar ao início.
     *
     * @param recordeAnterior o recorde guardado antes desta partida (0 se não havia nenhum)
     */
    private void mostrarAlertaDeFim(boolean novoRecorde, int recordeAnterior) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        camposDoFim = DialogFimBinding.inflate(getLayoutInflater());
        camposDoFim.textFimRotulo.setText(
                partida.isVitoria() ? R.string.fim_rotulo_vitoria : R.string.fim_rotulo_derrota);
        camposDoFim.textFimTitulo.setText(partida.isVitoria() ? R.string.fim_vitoria : R.string.fim_derrota);
        camposDoFim.textFimPontuacao.setText(Formatador.pontos(partida.getPontuacao()));
        Metal.dourar(camposDoFim.textFimPontuacao);
        camposDoFim.textFimNovoRecorde.setVisibility(novoRecorde ? View.VISIBLE : View.GONE);
        if (!novoRecorde) {
            camposDoFim.textFimRecordeAtual.setText(getString(R.string.fim_recorde_atual,
                    Formatador.pontos(preferencias.getRecorde())));
        } else if (recordeAnterior > 0) {
            // A pontuação em destaque já é o recorde novo: a linha conta quanto valia o antigo.
            camposDoFim.textFimRecordeAtual.setText(getString(R.string.fim_recorde_anterior,
                    Formatador.pontos(recordeAnterior)));
        } else {
            camposDoFim.textFimRecordeAtual.setText(R.string.fim_primeiro_recorde);
        }
        camposDoFim.textFimDiferencas.setText(getString(R.string.fim_valor_diferencas,
                partida.getQuantidadeEncontrada(), partida.getDiferencas().size()));
        camposDoFim.textFimTempo.setText(Formatador.duracao(partida.getDuracaoSegundos()));
        camposDoFim.textFimErros.setText(String.valueOf(partida.getErros()));

        camposDoFim.layoutFimBonusTempo.setVisibility(partida.getBonusDeTempo() > 0 ? View.VISIBLE : View.GONE);
        camposDoFim.textFimBonusTempo.setText(
                getString(R.string.ganho, Formatador.pontos(partida.getBonusDeTempo())));
        camposDoFim.layoutFimBonusSemErros.setVisibility(
                partida.getBonusSemErros() > 0 ? View.VISIBLE : View.GONE);
        camposDoFim.textFimBonusSemErros.setText(
                getString(R.string.ganho, Formatador.pontos(partida.getBonusSemErros())));
        mostrarSituacaoDoEnvio();

        alertaDeFim = new AlertDialog.Builder(this)
                .setView(camposDoFim.getRoot())
                .setCancelable(false)
                .setPositiveButton(R.string.jogar_novamente, (dialogo, botao) -> jogarNovamente())
                .setNegativeButton(R.string.tela_inicial, (dialogo, botao) -> finish())
                .show();
    }

    /** Atualiza, dentro do alerta de fim, a linha que diz se a partida chegou ao WebService. */
    private void mostrarSituacaoDoEnvio() {
        if (camposDoFim == null || isFinishing() || isDestroyed()) {
            return;
        }
        boolean enviando = situacaoDoEnvio == ENVIO_EM_ANDAMENTO;
        camposDoFim.progressEnvio.setVisibility(enviando ? View.VISIBLE : View.GONE);
        camposDoFim.imageEnvio.setVisibility(enviando ? View.GONE : View.VISIBLE);

        if (situacaoDoEnvio == FilaDeEnvio.REGISTRADA) {
            camposDoFim.imageEnvio.setImageResource(R.drawable.ic_confirmado);
            camposDoFim.imageEnvio.setColorFilter(ContextCompat.getColor(this, R.color.verde));
            camposDoFim.textEnvio.setText(getString(R.string.envio_ok, idNoServidor));
        } else if (situacaoDoEnvio == FilaDeEnvio.NA_FILA) {
            camposDoFim.imageEnvio.setImageResource(R.drawable.ic_nuvem_off);
            camposDoFim.imageEnvio.setColorFilter(ContextCompat.getColor(this, R.color.ambar));
            camposDoFim.textEnvio.setText(R.string.envio_pendente);
        } else if (situacaoDoEnvio == FilaDeEnvio.RECUSADA) {
            camposDoFim.imageEnvio.setImageResource(R.drawable.ic_nuvem_off);
            camposDoFim.imageEnvio.setColorFilter(ContextCompat.getColor(this, R.color.vermelhao_texto));
            camposDoFim.textEnvio.setText(getString(R.string.envio_recusado, motivoDaRecusa));
        } else {
            camposDoFim.textEnvio.setText(R.string.envio_andamento);
        }
    }

    private void jogarNovamente() {
        novaPartida();
        ligarRelogio();
    }

    // ----- Desistência -----

    /** AlertDialog de confirmação. Enquanto ele está aberto o relógio fica parado. */
    private void confirmarDesistencia() {
        if (partida == null) {
            finish();
            return;
        }
        if (partida.isEncerrada() || desistenciaAberta) {
            return;
        }
        desistenciaAberta = true;
        pararRelogio();
        // Com o relógio parado as imagens somem, para a pausa não virar tempo extra de procura.
        esconderImagens(true);
        AlertDialog confirmacao = new AlertDialog.Builder(this)
                .setCustomTitle(Alertas.titulo(this, R.string.desistir_titulo))
                .setMessage(R.string.desistir_mensagem)
                .setPositiveButton(R.string.desistir_continuar, null)
                .setNegativeButton(R.string.desistir_confirmar, (dialogo, botao) -> finish())
                .setOnDismissListener(dialogo -> {
                    desistenciaAberta = false;
                    if (!isFinishing()) {
                        esconderImagens(false);
                        ligarRelogio();
                    }
                })
                .show();
        Alertas.centralizarMensagem(confirmacao);
    }

    private void esconderImagens(boolean esconder) {
        float opacidade = esconder ? 0f : 1f;
        binding.quadroOriginal.animate().alpha(opacidade).setDuration(160).start();
        binding.quadroReplica.animate().alpha(opacidade).setDuration(160).start();
    }

    // ----- Guardar e recuperar a partida se o Android recriar a tela -----

    @Override
    protected void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        if (partida == null || cena == null) {
            return;
        }
        List<Diferenca> diferencas = partida.getDiferencas();
        int[] ids = new int[diferencas.size()];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = diferencas.get(i).getId();
        }
        estado.putBoolean(ESTADO_ENCERRADA, partida.isEncerrada());
        estado.putString(ESTADO_CENA, cena.getId());
        estado.putIntArray(ESTADO_DIFERENCAS, ids);
        estado.putIntArray(ESTADO_ENCONTRADAS, partida.getIdsEncontradas());
        estado.putInt(ESTADO_PONTUACAO, partida.getPontuacao());
        estado.putInt(ESTADO_SEQUENCIA, partida.getSequencia());
        estado.putInt(ESTADO_MAIOR_SEQUENCIA, partida.getMaiorSequencia());
        estado.putInt(ESTADO_ERROS, partida.getErros());
        estado.putInt(ESTADO_DICAS, partida.getDicasRestantes());
        estado.putLong(ESTADO_TEMPO_RESTANTE, partida.getTempoRestanteMs());
        estado.putLong(ESTADO_TEMPO_JOGADO, partida.getTempoJogadoMs());
    }

    private void restaurarPartida(Bundle estado) {
        int[] ids = estado.getIntArray(ESTADO_DIFERENCAS);
        int[] encontradas = estado.getIntArray(ESTADO_ENCONTRADAS);
        try {
            cena = repositorio.buscar(estado.getString(ESTADO_CENA, ""));
            if (cena == null || ids == null || encontradas == null) {
                throw new IOException("Partida guardada não pôde ser lida.");
            }
            List<Diferenca> diferencas = new ArrayList<>();
            for (int id : ids) {
                Diferenca diferenca = cena.buscarDiferenca(id);
                if (diferenca != null) {
                    diferencas.add(diferenca);
                }
            }
            prepararPartida(diferencas);
        } catch (IOException | JSONException erro) {
            avisarFalhaNasImagens();
            return;
        }

        partida.restaurar(
                estado.getInt(ESTADO_PONTUACAO),
                estado.getInt(ESTADO_SEQUENCIA),
                estado.getInt(ESTADO_MAIOR_SEQUENCIA),
                estado.getInt(ESTADO_ERROS),
                estado.getInt(ESTADO_DICAS),
                estado.getLong(ESTADO_TEMPO_RESTANTE),
                estado.getLong(ESTADO_TEMPO_JOGADO),
                encontradas);

        for (Diferenca diferenca : partida.getDiferencas()) {
            if (partida.foiEncontrada(diferenca)) {
                binding.quadroOriginal.marcarAcerto(diferenca, false);
                binding.quadroReplica.marcarAcerto(diferenca, false);
            }
        }
        atualizarPlacar(false);
        atualizarRelogio();
    }
}
