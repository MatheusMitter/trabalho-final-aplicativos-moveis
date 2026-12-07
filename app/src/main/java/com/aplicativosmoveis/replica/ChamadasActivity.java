package com.aplicativosmoveis.replica;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.aplicativosmoveis.replica.adapter.ChamadaAdapter;
import com.aplicativosmoveis.replica.databinding.ActivityChamadasBinding;
import com.aplicativosmoveis.replica.model.ChamadaHttp;
import com.aplicativosmoveis.replica.rede.RegistroHttp;
import com.aplicativosmoveis.replica.util.Tela;

import java.util.List;

/**
 * Tela "Chamadas HTTP": lista as requisições que o app fez ao WebService nesta sessão,
 * com o endereço, o código de resposta e os JSON enviado e recebido.
 * Existe para que a integração possa ser conferida sem precisar de outro programa.
 */
public class ChamadasActivity extends AppCompatActivity {

    private ActivityChamadasBinding binding;
    private final ChamadaAdapter adapter = new ChamadaAdapter();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Tela.ocuparTelaInteira(this);
        binding = ActivityChamadasBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Tela.afastarDasBarras(binding.getRoot());

        binding.recycler.setLayoutManager(new LinearLayoutManager(this));
        binding.recycler.setAdapter(adapter);
        binding.buttonVoltar.setOnClickListener(view -> finish());
        binding.buttonLimpar.setOnClickListener(view -> {
            RegistroHttp.limpar();
            mostrarChamadas();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        mostrarChamadas();
    }

    private void mostrarChamadas() {
        List<ChamadaHttp> chamadas = RegistroHttp.listar();
        adapter.mostrar(chamadas);
        binding.layoutVazio.setVisibility(chamadas.isEmpty() ? View.VISIBLE : View.GONE);
        binding.recycler.setVisibility(chamadas.isEmpty() ? View.INVISIBLE : View.VISIBLE);
    }
}
