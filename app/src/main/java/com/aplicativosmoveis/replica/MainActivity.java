package com.aplicativosmoveis.replica;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.inputmethod.EditorInfo;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.aplicativosmoveis.replica.adapter.PartidaRecenteAdapter;
import com.aplicativosmoveis.replica.databinding.ActivityMainBinding;
import com.aplicativosmoveis.replica.databinding.DialogPerfilBinding;
import com.aplicativosmoveis.replica.databinding.DialogRecordesBinding;
import com.aplicativosmoveis.replica.databinding.ItemRecordeBinding;
import com.aplicativosmoveis.replica.model.Dificuldade;
import com.aplicativosmoveis.replica.model.Jogada;
import com.aplicativosmoveis.replica.model.Vitoria;
import com.aplicativosmoveis.replica.rede.FilaDeEnvio;
import com.aplicativosmoveis.replica.rede.ServicoDeJogadas;
import com.aplicativosmoveis.replica.util.Alertas;
import com.aplicativosmoveis.replica.util.Avatar;
import com.aplicativosmoveis.replica.util.Formatador;
import com.aplicativosmoveis.replica.util.Metal;
import com.aplicativosmoveis.replica.util.Preferencias;
import com.aplicativosmoveis.replica.util.Ranking;
import com.aplicativosmoveis.replica.util.Tela;

import org.json.JSONException;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Tela inicial.
 *
 * De cima para baixo: o perfil do jogador com a posição dele no ranking, o nome do jogo, o
 * recorde guardado no aparelho (SharedPreferences), a faixa com as últimas partidas do jogador
 * (consultadas no WebService) e o botão do Histórico de Jogadas. No rodapé, sempre visíveis,
 * ficam a escolha da dificuldade e o botão que começa uma partida.
 */
public class MainActivity extends AppCompatActivity {

    private static final String ARQUIVO_DA_CAPA = "capa/capa.webp";
    private static final int PARTIDAS_NA_FAIXA = 7;
    private static final int LINHAS_DE_RECORDES = 3;

    // O que se sabe da posição do jogador no ranking.
    private static final int RANKING_CONSULTANDO = 0;
    private static final int RANKING_CONHECIDO = 1;
    private static final int RANKING_INDISPONIVEL = 2;

    private ActivityMainBinding binding;
    private Preferencias preferencias;
    private final PartidaRecenteAdapter adapterDaFaixa = new PartidaRecenteAdapter();
    private ObjectAnimator zoomDaCapa;

    // Resultado da consulta ao WebService feita ao entrar na tela.
    private List<Jogada> minhasPartidas;   // null enquanto não chega uma resposta válida
    private int situacaoDoRanking = RANKING_CONSULTANDO;
    private int posicaoNoRanking;
    private int jogadoresNoRanking;
    /** Número da consulta mais recente; resposta de consulta antiga é descartada. */
    private int consultaAtual;

    // Perfil: os lançadores abrem a câmera e a galeria e devolvem a imagem para esta tela.
    private ActivityResultLauncher<Void> camera;
    private ActivityResultLauncher<PickVisualMediaRequest> galeria;
    private AlertDialog alertaDoPerfil;
    private DialogPerfilBinding camposDoPerfil;   // só existe com o alerta do perfil aberto
    private int tipoEscolhido;
    private int avatarEscolhido;
    private Bitmap fotoEscolhida;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Tela.ocuparTelaInteira(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        // A capa vai de ponta a ponta da tela; só o conteúdo e o rodapé se afastam das barras do sistema.
        Tela.afastarDaBarraDeCima(binding.scrollConteudo);
        Tela.afastarDaBarraDeBaixo(binding.layoutAcoes);

        preferencias = new Preferencias(this);
        registrarCameraEGaleria();
        configurarCapa();
        configurarFaixa();
        configurarDificuldade();
        configurarAcoes();
        Metal.dourar(binding.textRecorde);

        if (savedInstanceState == null) {
            animarEntrada();
            if (preferencias.getApelido().isEmpty() && !preferencias.isPerfilOferecido()) {
                // Primeira abertura do app: o jogador se apresenta antes de começar.
                preferencias.marcarPerfilOferecido();
                binding.getRoot().post(() -> abrirPerfil(false));
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // O recorde e as partidas podem ter mudado na partida que acabou de terminar.
        mostrarPerfil();
        mostrarRecorde();
        mostrarSom();
        // Partidas jogadas sem conexão são enviadas quando o jogador volta para cá. As requisições
        // saem uma de cada vez, então a consulta abaixo já enxerga o que acabou de ser enviado.
        FilaDeEnvio.reenviarPendentes(this, null);
        consultarServico();
        if (zoomDaCapa != null) {
            zoomDaCapa.resume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (zoomDaCapa != null) {
            zoomDaCapa.pause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (alertaDoPerfil != null && alertaDoPerfil.isShowing()) {
            alertaDoPerfil.dismiss();
        }
    }

    // ----- Montagem da tela -----

    /** Mostra a ilustração da capa, se ela existir nos assets, com um zoom lento que vai e volta. */
    private void configurarCapa() {
        try (InputStream entrada = getAssets().open(ARQUIVO_DA_CAPA)) {
            binding.imageCapa.setImageBitmap(BitmapFactory.decodeStream(entrada));
        } catch (IOException erro) {
            // Sem a ilustração a tela continua funcionando: fica o fundo escuro com o clarão no título.
            return;
        }
        // A ilustração já tem a sua luz; o clarão desenhado por cima deixaria o título lavado.
        binding.viewFacho.setVisibility(View.GONE);
        if (!ValueAnimator.areAnimatorsEnabled()) {
            // Animações desligadas nas opções do aparelho: a capa fica parada.
            return;
        }
        zoomDaCapa = ObjectAnimator.ofPropertyValuesHolder(binding.imageCapa,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.08f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.08f));
        zoomDaCapa.setDuration(18_000);
        zoomDaCapa.setRepeatCount(ValueAnimator.INFINITE);
        zoomDaCapa.setRepeatMode(ValueAnimator.REVERSE);
        zoomDaCapa.start();
    }

    /** RecyclerView horizontal das últimas partidas, com uma seta de cada lado para rolar. */
    private void configurarFaixa() {
        binding.recyclerPartidas.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.recyclerPartidas.setAdapter(adapterDaFaixa);
        binding.recyclerPartidas.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recycler, int dx, int dy) {
                // Este aviso chega no meio do desenho da lista; mexer nas setas fica para logo depois.
                recycler.post(MainActivity.this::atualizarSetas);
            }
        });

        // Cada toque na seta anda um cartão: a largura dele mais o espaço até o vizinho.
        int passo = Math.round(142 * getResources().getDisplayMetrics().density);
        binding.buttonAnteriores.setOnClickListener(view -> binding.recyclerPartidas.smoothScrollBy(-passo, 0));
        binding.buttonSeguintes.setOnClickListener(view -> binding.recyclerPartidas.smoothScrollBy(passo, 0));
    }

    private void configurarDificuldade() {
        Dificuldade atual = preferencias.getDificuldade();
        binding.toggleDificuldade.check(botaoDa(atual));
        mostrarResumoDaDificuldade(atual);

        binding.toggleDificuldade.addOnButtonCheckedListener((grupo, idDoBotao, marcado) -> {
            if (!marcado) {
                return;
            }
            Dificuldade escolhida = dificuldadeDo(idDoBotao);
            preferencias.salvarDificuldade(escolhida);
            mostrarResumoDaDificuldade(escolhida);
        });
    }

    private void configurarAcoes() {
        binding.buttonNovaPartida.setOnClickListener(view -> iniciarPartida());
        binding.buttonHistorico.setOnClickListener(view -> abrirHistorico(HistoricoActivity.ABA_RECENTES));
        binding.buttonVerTodas.setOnClickListener(view -> abrirHistorico(HistoricoActivity.ABA_MINHAS));
        binding.buttonRecordes.setOnClickListener(view -> abrirRecordes());
        binding.layoutPerfil.setOnClickListener(view -> abrirPerfil(false));
        binding.buttonChamadas.setOnClickListener(view ->
                startActivity(new Intent(this, ChamadasActivity.class)));
        binding.buttonSom.setOnClickListener(view -> {
            preferencias.salvarSomAtivo(!preferencias.isSomAtivo());
            mostrarSom();
        });
    }

    /** Os blocos da tela entram um depois do outro, subindo de leve. */
    private void animarEntrada() {
        binding.imageCapa.startAnimation(AnimationUtils.loadAnimation(this, R.anim.aparecer));
        View[] blocos = {binding.layoutPerfil, binding.layoutTitulo, binding.layoutRecorde,
                binding.layoutPartidas, binding.buttonHistorico, binding.layoutAcoes};
        for (int i = 0; i < blocos.length; i++) {
            Animation entrada = AnimationUtils.loadAnimation(this, R.anim.subir);
            entrada.setStartOffset(120L + i * 80L);
            blocos[i].startAnimation(entrada);
        }
    }

    // ----- Consulta ao WebService: partidas do jogador e posição no ranking -----

    /**
     * Pede ao WebService as partidas deste jogo (GET). Da resposta saem as últimas partidas do
     * jogador, mostradas na faixa, e a posição dele entre todos os jogadores.
     */
    private void consultarServico() {
        final String apelido = preferencias.getApelido();
        final int consulta = ++consultaAtual;
        if (apelido.isEmpty()) {
            // Sem apelido não há de quem procurar partidas.
            minhasPartidas = null;
            mostrarAvisoNaFaixa(R.string.partidas_sem_perfil);
            return;
        }
        if (minhasPartidas == null) {
            mostrarFaixaCarregando();
        }

        ServicoDeJogadas.consultarParaRanking(chamada -> {
            if (isFinishing() || isDestroyed() || consulta != consultaAtual) {
                return;
            }
            List<Jogada> todas = null;
            if (chamada.deuCerto()) {
                try {
                    todas = ServicoDeJogadas.lerJogadas(chamada);
                } catch (JSONException erro) {
                    // Resposta fora do formato combinado: tratada como falha logo abaixo.
                }
            }
            if (todas == null) {
                minhasPartidas = null;
                situacaoDoRanking = RANKING_INDISPONIVEL;
                mostrarPerfil();
                mostrarAvisoNaFaixa(R.string.partidas_falha);
                return;
            }

            minhasPartidas = Ranking.doJogador(todas, apelido);
            situacaoDoRanking = RANKING_CONHECIDO;
            posicaoNoRanking = Ranking.posicaoDoJogador(todas, apelido);
            jogadoresNoRanking = Ranking.classificacao(todas).size();
            mostrarPerfil();
            mostrarFaixa();
        });
    }

    // ----- O que aparece -----

    private void mostrarPerfil() {
        String apelido = preferencias.getApelido();
        binding.imageAvatar.setImageDrawable(Avatar.doJogador(this));
        if (apelido.isEmpty()) {
            binding.textApelido.setText(R.string.perfil_criar);
            binding.textPosicao.setText(R.string.perfil_criar_detalhe);
            return;
        }
        binding.textApelido.setText(apelido);
        if (situacaoDoRanking == RANKING_INDISPONIVEL) {
            binding.textPosicao.setText(R.string.posicao_indisponivel);
        } else if (situacaoDoRanking == RANKING_CONSULTANDO) {
            binding.textPosicao.setText(R.string.posicao_consultando);
        } else if (posicaoNoRanking == 0) {
            binding.textPosicao.setText(R.string.posicao_sem_partidas);
        } else {
            binding.textPosicao.setText(getString(R.string.posicao_formatada,
                    posicaoNoRanking, jogadoresNoRanking));
        }
    }

    private void mostrarRecorde() {
        int recorde = preferencias.getRecorde();
        binding.textRecorde.setText(Formatador.pontos(recorde));
        if (recorde == 0) {
            binding.textRecordeDetalhe.setText(R.string.recorde_sem_partidas);
        } else {
            binding.textRecordeDetalhe.setText(getString(R.string.recorde_detalhe,
                    Formatador.dataBrasileira(preferencias.getDataDoRecorde()),
                    getString(preferencias.getDificuldadeDoRecorde().getNome())));
        }
    }

    private void mostrarFaixa() {
        if (minhasPartidas.isEmpty()) {
            mostrarAvisoNaFaixa(R.string.partidas_vazio);
            return;
        }
        // O serviço entrega da mais recente para a mais antiga; a faixa mostra só as primeiras.
        int quantidade = Math.min(PARTIDAS_NA_FAIXA, minhasPartidas.size());
        adapterDaFaixa.mostrar(minhasPartidas.subList(0, quantidade));
        binding.progressPartidas.setVisibility(View.GONE);
        binding.textPartidasAviso.setVisibility(View.GONE);
        binding.layoutFaixa.setVisibility(View.VISIBLE);
        binding.recyclerPartidas.scrollToPosition(0);
        // As setas dependem do tamanho da lista já desenhada, por isso são conferidas depois.
        binding.recyclerPartidas.post(this::atualizarSetas);
    }

    private void mostrarFaixaCarregando() {
        binding.progressPartidas.setVisibility(View.VISIBLE);
        binding.textPartidasAviso.setVisibility(View.GONE);
        binding.layoutFaixa.setVisibility(View.INVISIBLE);
    }

    private void mostrarAvisoNaFaixa(int texto) {
        binding.textPartidasAviso.setText(texto);
        binding.textPartidasAviso.setVisibility(View.VISIBLE);
        binding.progressPartidas.setVisibility(View.GONE);
        binding.layoutFaixa.setVisibility(View.INVISIBLE);
    }

    /**
     * Cada seta só fica acesa quando ainda há cartões escondidos para o lado dela.
     * Se todos os cartões cabem na tela, as duas somem.
     */
    private void atualizarSetas() {
        boolean haAntes = binding.recyclerPartidas.canScrollHorizontally(-1);
        boolean haDepois = binding.recyclerPartidas.canScrollHorizontally(1);
        int visibilidade = haAntes || haDepois ? View.VISIBLE : View.GONE;
        binding.buttonAnteriores.setVisibility(visibilidade);
        binding.buttonSeguintes.setVisibility(visibilidade);
        binding.buttonAnteriores.setEnabled(haAntes);
        binding.buttonSeguintes.setEnabled(haDepois);
    }

    private void mostrarSom() {
        boolean ativo = preferencias.isSomAtivo();
        binding.buttonSom.setIconResource(ativo ? R.drawable.ic_som_ligado : R.drawable.ic_som_desligado);
        binding.buttonSom.setContentDescription(getString(
                ativo ? R.string.descricao_som_ligado : R.string.descricao_som_desligado));
    }

    private void mostrarResumoDaDificuldade(Dificuldade dificuldade) {
        String dicas = getResources().getQuantityString(R.plurals.dicas,
                dificuldade.getDicas(), dificuldade.getDicas());
        binding.textDificuldadeResumo.setText(getString(R.string.dificuldade_resumo,
                dificuldade.getTempoSegundos(),
                Formatador.multiplicador(dificuldade.getMultiplicador()),
                dificuldade.getPenalidadeSegundos(),
                dicas));
    }

    private int botaoDa(Dificuldade dificuldade) {
        switch (dificuldade) {
            case VISITANTE:
                return R.id.buttonVisitante;
            case PERITO:
                return R.id.buttonPerito;
            default:
                return R.id.buttonCurador;
        }
    }

    private Dificuldade dificuldadeDo(int idDoBotao) {
        if (idDoBotao == R.id.buttonVisitante) {
            return Dificuldade.VISITANTE;
        }
        if (idDoBotao == R.id.buttonPerito) {
            return Dificuldade.PERITO;
        }
        return Dificuldade.CURADOR;
    }

    // ----- Ações -----

    private void iniciarPartida() {
        if (preferencias.getApelido().isEmpty()) {
            // O apelido identifica o jogador no WebService, então é pedido antes da primeira partida.
            abrirPerfil(true);
        } else {
            abrirJogo();
        }
    }

    private void abrirJogo() {
        Intent intent = new Intent(this, JogoActivity.class);
        intent.putExtra(JogoActivity.EXTRA_DIFICULDADE, preferencias.getDificuldade().name());
        startActivity(intent);
    }

    private void abrirHistorico(String aba) {
        Intent intent = new Intent(this, HistoricoActivity.class);
        intent.putExtra(HistoricoActivity.EXTRA_ABA, aba);
        startActivity(intent);
    }

    // ----- Perfil: apelido, avatar pronto ou foto -----

    /** Prepara a abertura da câmera e da galeria. O Android exige que isso seja feito no onCreate. */
    private void registrarCameraEGaleria() {
        // A câmera do aparelho devolve uma foto pequena, suficiente para o avatar.
        camera = registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), foto -> {
            if (foto != null && camposDoPerfil != null) {
                usarFoto(Avatar.recortar(foto));
            }
        });
        galeria = registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), endereco -> {
            if (endereco == null || camposDoPerfil == null) {
                return;
            }
            try {
                usarFoto(Avatar.abrirDaGaleria(this, endereco));
            } catch (IOException erro) {
                Toast.makeText(this, R.string.perfil_falha_foto, Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * AlertDialog do perfil: o jogador escolhe o apelido e o avatar (foto ou um dos prontos).
     * Nada é gravado antes do toque em "Salvar".
     *
     * @param iniciarDepois true quando o alerta foi aberto pelo botão "Nova partida"
     */
    private void abrirPerfil(boolean iniciarDepois) {
        if (camposDoPerfil != null) {
            return;
        }
        boolean primeiraVez = preferencias.getApelido().isEmpty();
        camposDoPerfil = DialogPerfilBinding.inflate(getLayoutInflater());

        tipoEscolhido = preferencias.getAvatarTipo();
        avatarEscolhido = preferencias.getAvatarIndice();
        fotoEscolhida = Avatar.lerFoto(this);
        if (fotoEscolhida == null) {
            tipoEscolhido = Avatar.TIPO_PRONTO;
        }

        // O apelido já salvo entra sem a animação do rótulo "Apelido": com ela, o rótulo ainda
        // estaria subindo, por cima do texto, enquanto o alerta aparece.
        camposDoPerfil.layoutApelido.setHintAnimationEnabled(false);
        camposDoPerfil.editApelido.setText(preferencias.getApelido());
        camposDoPerfil.layoutApelido.setHintAnimationEnabled(true);
        camposDoPerfil.editApelido.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence texto, int inicio, int quantidade, int depois) { }

            @Override
            public void onTextChanged(CharSequence texto, int inicio, int antes, int quantidade) { }

            @Override
            public void afterTextChanged(Editable texto) {
                // A inicial desenhada nos avatares acompanha o apelido que está sendo digitado.
                camposDoPerfil.layoutApelido.setError(null);
                mostrarAvataresDoPerfil();
            }
        });
        camposDoPerfil.buttonCamera.setOnClickListener(view -> abrirCamera());
        camposDoPerfil.buttonGaleria.setOnClickListener(view -> galeria.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        montarAvataresProntos();
        mostrarAvataresDoPerfil();

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setCustomTitle(Alertas.titulo(this,
                        primeiraVez ? R.string.perfil_titulo_primeira_vez : R.string.perfil_titulo))
                .setView(camposDoPerfil.getRoot())
                .setPositiveButton(R.string.salvar, null)
                .setNegativeButton(primeiraVez ? R.string.perfil_agora_nao : R.string.cancelar, null)
                .create();
        // O clique do botão é ligado aqui, e não no Builder, para o alerta não fechar
        // quando o apelido estiver vazio.
        dialogo.setOnShowListener(aberto -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(botao -> salvarPerfil(dialogo, iniciarDepois)));
        // A tecla de concluir do teclado vale como o botão "Salvar".
        camposDoPerfil.editApelido.setOnEditorActionListener((campo, acao, evento) -> {
            if (acao != EditorInfo.IME_ACTION_DONE) {
                return false;
            }
            salvarPerfil(dialogo, iniciarDepois);
            return true;
        });
        dialogo.setOnDismissListener(fechado -> {
            alertaDoPerfil = null;
            camposDoPerfil = null;
            fotoEscolhida = null;
        });
        alertaDoPerfil = dialogo;
        dialogo.show();
    }

    /** Cria os avatares prontos dentro da grade do alerta, quatro por linha. */
    private void montarAvataresProntos() {
        float densidade = getResources().getDisplayMetrics().density;
        int lado = Math.round(58 * densidade);
        int margem = Math.round(5 * densidade);
        int folga = Math.round(5 * densidade);

        for (int indice = 0; indice < Avatar.QUANTIDADE_DE_PRONTOS; indice++) {
            final int escolhido = indice;
            ImageView avatar = new ImageView(this);
            GridLayout.LayoutParams medidas = new GridLayout.LayoutParams();
            medidas.width = lado;
            medidas.height = lado;
            medidas.setMargins(margem, margem, margem, margem);
            avatar.setLayoutParams(medidas);
            avatar.setPadding(folga, folga, folga, folga);
            avatar.setBackgroundResource(R.drawable.anel_de_escolha);
            avatar.setContentDescription(getString(R.string.descricao_avatar_pronto, indice + 1));
            avatar.setOnClickListener(view -> {
                tipoEscolhido = Avatar.TIPO_PRONTO;
                avatarEscolhido = escolhido;
                mostrarAvataresDoPerfil();
            });
            camposDoPerfil.gridAvatares.addView(avatar);
        }
    }

    /** Atualiza, no alerta, o avatar grande do alto e o aro dourado do avatar pronto escolhido. */
    private void mostrarAvataresDoPerfil() {
        CharSequence digitado = camposDoPerfil.editApelido.getText();
        String apelido = digitado == null ? "" : digitado.toString();

        for (int indice = 0; indice < camposDoPerfil.gridAvatares.getChildCount(); indice++) {
            ImageView avatar = (ImageView) camposDoPerfil.gridAvatares.getChildAt(indice);
            avatar.setImageDrawable(Avatar.pronto(this, indice, apelido));
            avatar.setSelected(tipoEscolhido == Avatar.TIPO_PRONTO && indice == avatarEscolhido);
        }
        camposDoPerfil.imageEscolhido.setImageDrawable(
                tipoEscolhido == Avatar.TIPO_FOTO && fotoEscolhida != null
                        ? Avatar.redondo(this, fotoEscolhida)
                        : Avatar.pronto(this, avatarEscolhido, apelido));
    }

    private void abrirCamera() {
        if (!temCamera()) {
            Toast.makeText(this, R.string.perfil_sem_camera, Toast.LENGTH_LONG).show();
            return;
        }
        try {
            camera.launch(null);
        } catch (ActivityNotFoundException erro) {
            // Há câmera, mas nenhum aplicativo instalado para tirar a foto.
            Toast.makeText(this, R.string.perfil_falha_camera, Toast.LENGTH_LONG).show();
        }
    }

    /** Confere se o aparelho tem alguma câmera antes de pedir a foto ao aplicativo de câmera. */
    private boolean temCamera() {
        CameraManager cameras = (CameraManager) getSystemService(CAMERA_SERVICE);
        try {
            return cameras != null && cameras.getCameraIdList().length > 0;
        } catch (CameraAccessException erro) {
            return false;
        }
    }

    private void usarFoto(Bitmap foto) {
        fotoEscolhida = foto;
        tipoEscolhido = Avatar.TIPO_FOTO;
        mostrarAvataresDoPerfil();
    }

    private void salvarPerfil(AlertDialog dialogo, boolean iniciarDepois) {
        CharSequence digitado = camposDoPerfil.editApelido.getText();
        String apelido = digitado == null ? "" : digitado.toString().trim();
        if (apelido.isEmpty()) {
            camposDoPerfil.layoutApelido.setError(getString(R.string.apelido_vazio));
            return;
        }
        if (tipoEscolhido == Avatar.TIPO_FOTO && fotoEscolhida != null) {
            // Só grava de novo se a foto mudou: regravar o mesmo JPEG perderia um pouco de qualidade.
            if (fotoEscolhida != Avatar.lerFoto(this)) {
                try {
                    Avatar.salvarFoto(this, fotoEscolhida);
                } catch (IOException erro) {
                    Toast.makeText(this, R.string.perfil_falha_foto, Toast.LENGTH_LONG).show();
                    return;
                }
            }
        } else {
            // Com um avatar pronto escolhido, a foto antiga não tem mais uso e sai do aparelho.
            tipoEscolhido = Avatar.TIPO_PRONTO;
            Avatar.apagarFoto(this);
        }
        boolean trocouDeApelido = !Ranking.mesmoJogador(apelido, preferencias.getApelido());
        preferencias.salvarApelido(apelido);
        preferencias.salvarAvatar(tipoEscolhido, avatarEscolhido);
        dialogo.dismiss();

        if (trocouDeApelido) {
            // Outro apelido tem outras partidas e outra posição: tudo é consultado de novo.
            minhasPartidas = null;
            situacaoDoRanking = RANKING_CONSULTANDO;
            consultarServico();
        }
        mostrarPerfil();
        if (iniciarDepois) {
            abrirJogo();
        }
    }

    // ----- Meus recordes -----

    /** AlertDialog com as melhores pontuações do jogador (WebService) e as vitórias mais rápidas. */
    private void abrirRecordes() {
        DialogRecordesBinding campos = DialogRecordesBinding.inflate(getLayoutInflater());
        String apelido = preferencias.getApelido();
        campos.textRecordeLocal.setText(Formatador.pontos(preferencias.getRecorde()));
        Metal.dourar(campos.textRecordeLocal);

        if (minhasPartidas == null) {
            // Sem apelido ou sem resposta do WebService não há pontuações para listar.
            campos.textSemPontuacoes.setText(apelido.isEmpty()
                    ? R.string.recordes_sem_pontuacoes : R.string.recordes_sem_resposta);
            campos.textSemPontuacoes.setVisibility(View.VISIBLE);
        } else if (minhasPartidas.isEmpty()) {
            campos.textSemPontuacoes.setText(R.string.recordes_sem_pontuacoes);
            campos.textSemPontuacoes.setVisibility(View.VISIBLE);
        } else {
            List<Jogada> melhores = Ranking.melhores(minhasPartidas, LINHAS_DE_RECORDES);
            for (int i = 0; i < melhores.size(); i++) {
                Jogada jogada = melhores.get(i);
                acrescentarRecorde(campos.layoutPontuacoes, i + 1,
                        Formatador.pontos(jogada.getPontuacao()),
                        getString(R.string.recorde_detalhe_pontuacao,
                                Formatador.dataBrasileira(jogada.getData()),
                                Formatador.duracao(jogada.getDuracao())));
            }
        }

        List<Vitoria> rapidas = Ranking.maisRapidas(preferencias.getVitorias(), apelido, LINHAS_DE_RECORDES);
        campos.textSemTempos.setVisibility(rapidas.isEmpty() ? View.VISIBLE : View.GONE);
        for (int i = 0; i < rapidas.size(); i++) {
            Vitoria vitoria = rapidas.get(i);
            acrescentarRecorde(campos.layoutTempos, i + 1,
                    Formatador.duracao(vitoria.getDuracao()),
                    getString(R.string.recorde_detalhe_tempo,
                            Formatador.pontos(vitoria.getPontuacao()),
                            getString(vitoria.getDificuldade().getNome()),
                            Formatador.dataBrasileira(vitoria.getData())));
        }

        new AlertDialog.Builder(this)
                .setCustomTitle(Alertas.titulo(this, R.string.recordes_titulo))
                .setView(campos.getRoot())
                .setPositiveButton(R.string.fechar, null)
                .show();
    }

    /** Cria uma linha do alerta de recordes: medalha do lugar, valor em destaque e detalhe. */
    private void acrescentarRecorde(LinearLayout lista, int lugar, String valor, String detalhe) {
        ItemRecordeBinding linha = ItemRecordeBinding.inflate(getLayoutInflater(), lista, false);
        int metal = ContextCompat.getColor(this, Metal.cor(lugar));
        linha.textLugar.setText(String.valueOf(lugar));
        linha.textLugar.setBackgroundTintList(ColorStateList.valueOf(metal));
        linha.textValor.setText(valor);
        linha.textValor.setTextColor(lugar == 1 ? metal : ContextCompat.getColor(this, R.color.texto));
        linha.textDetalhe.setText(detalhe);
        lista.addView(linha.getRoot());
    }
}
