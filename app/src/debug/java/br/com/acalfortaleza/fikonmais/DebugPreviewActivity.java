package br.com.acalfortaleza.fikonmais;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.FrameLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import br.com.acalfortaleza.fikonmais.adapters.ClientesAdapter;
import br.com.acalfortaleza.fikonmais.adapters.OrcamentoAdapter;
import br.com.acalfortaleza.fikonmais.adapters.PedidosAdapter;
import br.com.acalfortaleza.fikonmais.helper.FikonApiClient;
import br.com.acalfortaleza.fikonmais.models.Cliente;
import br.com.acalfortaleza.fikonmais.models.ItemPedidos;
import br.com.acalfortaleza.fikonmais.models.Orcamento;
import br.com.acalfortaleza.fikonmais.models.Pedidos;
import br.com.acalfortaleza.fikonmais.models.fikon.FikonCliente;
import br.com.acalfortaleza.fikonmais.models.fikon.FikonClienteResponse;

/**
 * SOMENTE DEBUG. Mostra as telas do redesign com dados fictícios, sem login nem rede:
 *   adb shell am start -n br.com.acalfortaleza.fikonmais/.DebugPreviewActivity --es tela home
 * Telas: home, clientes, orcamentos, pedidos. Usa os adapters reais (também testa a montagem).
 */
public class DebugPreviewActivity extends AppCompatActivity {

    private static final String CLIENTE_JSON = "{\"sucesso\":true,\"dados\":[{"
            + "\"codigo\":\"C100004\",\"classe\":\"Pessoa Fisica\",\"celular\":\"(85) 99876-5432\","
            + "\"email\":\"joao@email.com\",\"razaoSocial\":\"\",\"observacao\":\"\",\"fone\":\"085 4932016\","
            + "\"fiscal\":{\"inscEstadual\":\"\"},\"chave\":679818,\"nome\":\"JOAO TELES NOGUEIRA\",\"vendedor\":\"JOAO CONSULTOR\","
            + "\"enderecoPrincipal\":{\"bairro\":\"Itaperi\",\"numero\":\"1671\",\"uf\":\"CE\",\"logradouro\":\"BETEL\","
            + "\"complemento\":\"BL. C AP. 107\",\"cidade\":\"Fortaleza\",\"cep\":\"60741810\",\"tipoLogradouro\":\"Rua\"},"
            + "\"pessoal\":{\"sexo\":\"M\",\"nascimento\":\"1985-04-12\",\"rg\":\"\"},"
            + "\"cpfcnpj\":\"218.309.752-34\"},{"
            + "\"codigo\":\"C100010\",\"classe\":\"Pessoa Juridica\",\"celular\":\"\",\"email\":\"\","
            + "\"razaoSocial\":\"CONSTRUTORA EXEMPLO\",\"fone\":\"(85) 3333-0000\","
            + "\"fiscal\":{\"inscEstadual\":\"061234567\"},\"chave\":679900,\"nome\":\"CONSTRUTORA EXEMPLO LTDA\",\"vendedor\":\"\","
            + "\"cpfcnpj\":\"12.345.678/0001-90\"}]}";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessaoFicticia(this);
        String tela = getIntent().getStringExtra("tela");
        if (tela == null || "home".equals(tela)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        RecyclerView lista = new RecyclerView(this);
        lista.setLayoutManager(new LinearLayoutManager(this));
        lista.setClipToPadding(false);
        int pad = (int) (8 * getResources().getDisplayMetrics().density);
        lista.setPadding(0, pad, 0, pad);
        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(androidx.core.content.ContextCompat.getColor(this, R.color.background));
        raiz.addView(lista);
        setContentView(raiz);

        List<Cliente> clientes = clientes();
        switch (tela) {
            case "clientes":
                setTitle("Clientes (prévia)");
                lista.setAdapter(new ClientesAdapter(this, clientes, false, false, 1));
                break;
            case "orcamentos":
                setTitle("Orçamentos (prévia)");
                lista.setAdapter(new OrcamentoAdapter(this, orcamentos(clientes)));
                break;
            case "pedidos":
                setTitle("Pedidos (prévia)");
                lista.setAdapter(new PedidosAdapter(this, pedidos(clientes)));
                break;
            default:
                finish();
        }
    }

    /** Sessão local fictícia para as telas que leem o usuário salvo. Nada vai para a rede. */
    static void sessaoFicticia(Context context) {
        SharedPreferences.Editor e = context.getSharedPreferences("usuario.salvo", MODE_PRIVATE).edit();
        e.putString("nome", "JOAO CONSULTOR");
        e.putString("filial", "LOJA CENTRO");
        e.putString("filialorig", "LOJA CENTRO");
        e.putString("codigo", "42");
        e.putInt("codfil", 5);
        e.putString("isgerente", "SIM");
        e.putString("cargo", "");
        e.putString("cpf", "98765432100");
        e.putInt("chaveEstabelecimento", 10101);
        e.apply();
    }

    private List<Cliente> clientes() {
        List<Cliente> lista = new ArrayList<>();
        try {
            FikonClienteResponse r = new Gson().fromJson(CLIENTE_JSON, FikonClienteResponse.class);
            Method map = FikonApiClient.class.getDeclaredMethod("mapCliente", FikonCliente.class);
            map.setAccessible(true);
            for (FikonCliente c : r.getDados()) {
                lista.add((Cliente) map.invoke(null, c));
            }
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
        return lista;
    }

    private List<Orcamento> orcamentos(List<Cliente> clientes) {
        List<Orcamento> lista = new ArrayList<>();
        String[] status = {"Pendente", "Concluido", "Vencido"};
        // O terceiro cliente imita a lista resumida da Fikon: só o nome, sem documento.
        Cliente soNome = new Cliente();
        soNome.setNomcli("MARIA EXEMPLO DA SILVA");
        soNome.setCgccpf("");
        soNome.setNatjur("F");
        for (int i = 0; i < 3; i++) {
            Orcamento o = new Orcamento();
            o.setNumorc(47400001 + i);
            o.setCliente(i < 2 ? clientes.get(i) : soNome);
            o.setStatus(status[i]);
            o.setVlTotal(754.8 + i * 377.4);
            o.setDtValidade("2026-11-3" + i);
            o.setConsultor("JOAO CONSULTOR");
            o.setPmargRent(31.2 + i * 1.3);
            o.setItens(new ArrayList<>());
            lista.add(o);
        }
        return lista;
    }

    private List<Pedidos> pedidos(List<Cliente> clientes) {
        List<Pedidos> lista = new ArrayList<>();
        int[] status = {1, 6, 8};
        for (int i = 0; i < 3; i++) {
            Pedidos p = new Pedidos();
            p.setNumpedven(47300001 + i);
            p.setCliente(clientes.get(i % clientes.size()));
            p.setConsultor("JOAO CONSULTOR");
            p.setVlTotal(754.8 + i * 210.5);
            p.setCodStatus(status[i]);
            p.setStatus("");
            p.setDtpedido("2026-11-1" + i);
            p.setLote(i == 1 ? "20521" : "");
            p.setEncomenda(i == 2 ? "E" : "");
            p.setPmargRent(33.0 + i);
            p.setItens(new ArrayList<ItemPedidos>());
            lista.add(p);
        }
        return lista;
    }
}
