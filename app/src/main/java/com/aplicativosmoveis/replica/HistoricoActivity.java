package com.aplicativosmoveis.replica;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.aplicativosmoveis.replica.adapter.JogadaAdapter;
import com.aplicativosmoveis.replica.databinding.ActivityHistoricoBinding;
import com.aplicativosmoveis.replica.model.Jogada;
import com.aplicativosmoveis.replica.rede.ClienteHttp;
import com.aplicativosmoveis.replica.rede.FilaDeEnvio;
import com.aplicativosmoveis.replica.rede.ServicoDeJogadas;
import com.aplicativosmoveis.replica.util.Preferencias;
import com.aplicativosmoveis.replica.util.Ranking;
import com.aplicativosmoveis.replica.util.Tela;

import org.json.JSONException;

import java.util.List;

/**
 * Tela "Histórico de Jogadas".
 *
 * Mostra, em um RecyclerView, uma de três listas: as 10 partidas mais recentes, o Top 10 de
 * pontuação ou as partidas do próprio jogador. As três vêm sempre de uma consulta GET ao
 * WebService: nada é guardado ou inventado no app. Se não houver registros ou a consulta falhar,
 * a tela avisa o motivo.
 */
public class HistoricoActivity extends AppCompatActivity {

    /** Extra opcional do Intent: com qual aba a tela deve abrir. */
    public static final String EXTRA_ABA = "com.aplicativosmoveis.replica.ABA";
    public static final String ABA_RECENTES = "recentes";
    public static final String ABA_MELHORES = "melhores";
    public static final String ABA_MINHAS = "minhas";

    private ActivityHistoricoBinding binding;
    private Preferencias preferencias;
    private final JogadaAdapter adapter = new JogadaAdapter();

    /** Número da consulta mais recente; resposta de consulta antiga é descartada. */
    private int consultaAtual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Tela.ocuparTelaInteira(this);
        binding = ActivityHistoricoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Tela.afastarDasBarras(binding.getRoot());

        preferencias = new Preferencias(this);
        binding.textSubtitulo.setText(getString(R.string.historico_subtitulo, ServicoDeJogadas.GRUPO));
        binding.recycler.setLayoutManager(new LinearLayoutManager(this));
        binding.recycler.setAdapter(adapter);
        if (savedInstanceState == null) {
            // Depois de uma recriação da tela, o próprio grupo de botões lembra a aba marcada.
            binding.toggleLista.check(botaoDa(getIntent().getStringExtra(EXTRA_ABA)));
        }
        configurarAcoes();
    }

    @Override
    protected void onResume() {
        super.onResume();
        atualizar();
    }

    /**
     * Reenvia as partidas que ficaram na fila e consulta a lista de novo. Acontece ao abrir a tela
     * e nos botões de atualizar e de tentar novamente.
     */
    private void atualizar() {
        // Se sobrou partida jogada sem conexão, o reenvio é pedido antes da consulta. As requisições
        // saem uma de cada vez, na ordem dos pedidos, então a consulta já traz o que acabou de entrar.
        mostrarPendentes();
        FilaDeEnvio.reenviarPendentes(this, (situacao, idNoServidor, motivo) -> {
            if (!isFinishing() && !isDestroyed()) {
                mostrarPendentes();
            }
        });
        carregar();
    }

    private void configurarAcoes() {
        binding.buttonVoltar.setOnClickListener(view -> finish());
        binding.buttonAtualizar.setOnClickListener(view -> atualizar());
        binding.buttonTentar.setOnClickListener(view -> atualizar());
        binding.toggleLista.addOnButtonCheckedListener((grupo, idDoBotao, marcado) -> {
            if (marcado) {
                carregar();
            }
        });
    }

    private int botaoDa(String aba) {
        if (ABA_MELHORES.equals(aba)) {
            return R.id.buttonMelhores;
        }
        if (ABA_MINHAS.equals(aba)) {
            return R.id.buttonMinhas;
        }
        return R.id.buttonRecentes;
    }

    /** Faz a consulta GET da aba escolhida e mostra o resultado quando ele chegar. */
    private void carregar() {
        final int consulta = ++consultaAtual;
        final int aba = binding.toggleLista.getCheckedButtonId();
        final String apelido = preferencias.getApelido();
        mostrarLegenda(aba, apelido);

        if (aba == R.id.buttonMinhas && apelido.isEmpty()) {
            // Sem apelido não há de quem procurar partidas: nem chega a consultar.
            mostrarAviso(R.drawable.ic_historico, getString(R.string.historico_sem_perfil_titulo),
                    getString(R.string.historico_sem_perfil_detalhe), false);
            return;
        }
        mostrarCarregando();

        ClienteHttp.AoConcluir aoConcluir = chamada -> {
            if (isFinishing() || isDestroyed() || consulta != consultaAtual) {
                return;
            }
            if (chamada.getCodigo() == 0) {
                // Nem houve resposta: aparelho sem internet, servidor fora do ar ou tempo esgotado.
                mostrarFalha(getString(R.string.historico_falha_sem_resposta));
                return;
            }
            if (!chamada.deuCerto()) {
                mostrarFalha(getString(R.string.historico_falha_do_servidor,
                        ServicoDeJogadas.lerMensagemDeErro(chamada)));
                return;
            }
            try {
                List<Jogada> jogadas = ServicoDeJogadas.lerJogadas(chamada);
                if (aba == R.id.buttonMelhores) {
                    // O servidor não ordena por pontuação: o Top 10 é separado aqui.
                    jogadas = Ranking.melhores(jogadas, ServicoDeJogadas.QUANTIDADE_EXIBIDA);
                } else if (aba == R.id.buttonMinhas) {
                    // O serviço já filtra pelo apelido; aqui só se garante a mesma regra da tela inicial.
                    jogadas = Ranking.doJogador(jogadas, apelido);
                }
                if (jogadas.isEmpty()) {
                    mostrarVazio(aba);
                } else {
                    mostrarLista(jogadas, aba == R.id.buttonMelhores);
                }
            } catch (JSONException erro) {
                // O servidor respondeu, mas não com o JSON combinado.
                mostrarFalha(getString(R.string.historico_falha_de_formato));
            }
        };

        if (aba == R.id.buttonMelhores) {
            ServicoDeJogadas.consultarParaRanking(aoConcluir);
        } else if (aba == R.id.buttonMinhas) {
            ServicoDeJogadas.consultarDoJogador(apelido, aoConcluir);
        } else {
            ServicoDeJogadas.consultarRecentes(aoConcluir);
        }
    }

    // ----- Estados da tela -----

    /** A linha acima da lista diz o que a aba escolhida está mostrando. */
    private void mostrarLegenda(int aba, String apelido) {
        if (aba == R.id.buttonMelhores) {
            binding.textLegenda.setText(R.string.legenda_melhores);
        } else if (aba == R.id.buttonMinhas) {
            binding.textLegenda.setText(apelido.isEmpty()
                    ? getString(R.string.legenda_minhas_sem_perfil)
                    : getString(R.string.legenda_minhas, apelido));
        } else {
            binding.textLegenda.setText(R.string.legenda_recentes);
        }
    }

    private void mostrarCarregando() {
        binding.progress.setVisibility(View.VISIBLE);
        binding.recycler.setVisibility(View.INVISIBLE);
        binding.layoutAviso.setVisibility(View.GONE);
    }

    private void mostrarLista(List<Jogada> jogadas, boolean emOrdemDePontuacao) {
        adapter.mostrar(jogadas, preferencias.getApelido(), emOrdemDePontuacao);
        binding.progress.setVisibility(View.GONE);
        binding.layoutAviso.setVisibility(View.GONE);
        binding.recycler.setVisibility(View.VISIBLE);
        binding.recycler.scrollToPosition(0);
        // As linhas entram uma depois da outra (res/anim/entrada_da_lista.xml).
        binding.recycler.scheduleLayoutAnimation();
    }

    private void mostrarVazio(int aba) {
        boolean minhas = aba == R.id.buttonMinhas;
        mostrarAviso(R.drawable.ic_historico,
                getString(minhas ? R.string.historico_minhas_vazio_titulo : R.string.historico_vazio_titulo),
                getString(minhas ? R.string.historico_minhas_vazio_detalhe : R.string.historico_vazio_detalhe),
                false);
    }

    private void mostrarFalha(String explicacao) {
        mostrarAviso(R.drawable.ic_nuvem_off, getString(R.string.historico_falha_titulo), explicacao, true);
    }

    private void mostrarAviso(int icone, String titulo, String detalhe, boolean podeTentarDeNovo) {
        binding.imageAviso.setImageResource(icone);
        binding.textAvisoTitulo.setText(titulo);
        binding.textAvisoDetalhe.setText(detalhe);
        binding.buttonTentar.setVisibility(podeTentarDeNovo ? View.VISIBLE : View.GONE);
        binding.progress.setVisibility(View.GONE);
        binding.recycler.setVisibility(View.INVISIBLE);
        binding.layoutAviso.setVisibility(View.VISIBLE);
    }

    private void mostrarPendentes() {
        int pendentes = FilaDeEnvio.contarPendentes(this);
        binding.textPendentes.setVisibility(pendentes > 0 ? View.VISIBLE : View.GONE);
        binding.textPendentes.setText(getResources().getQuantityString(
                R.plurals.partidas_pendentes, pendentes, pendentes));
    }
}
