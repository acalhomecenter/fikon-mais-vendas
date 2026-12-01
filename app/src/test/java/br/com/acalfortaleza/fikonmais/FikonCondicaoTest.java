package br.com.acalfortaleza.fikonmais;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.junit.Test;

import br.com.acalfortaleza.fikonmais.models.fikon.FikonCondPagamento;
import br.com.acalfortaleza.fikonmais.models.fikon.FikonCondicao;

/** Condições de pagamento com o retorno real de pedidos/pesquisarCondicoes. */
public class FikonCondicaoTest {

    private static final String RETORNO = "{\"erros\":[],\"condicoes\":["
            + "{\"codigo\":\"Dinheiro\",\"chave\":280001,\"tipoParcelamento\":null,\"nome\":null,"
            + "\"tipoDeDocumento\":[{\"chave\":\"-1899931623\",\"codigo\":\"DH\",\"nome\":\"Dinheiro\"}],"
            + "\"valorMinimoDaParcela\":0.01,\"numParcelas\":{\"maximo\":1,\"minimo\":1},\"bandeira\":[],\"rede\":null},"
            + "{\"codigo\":\"Boleto 1X a 6X\",\"chave\":280003,\"tipoParcelamento\":null,\"nome\":null,"
            + "\"tipoDeDocumento\":[{\"chave\":\"-1898188229\",\"codigo\":\"BO\",\"nome\":\"Boleto\"}],"
            + "\"valorMinimoDaParcela\":80,\"numParcelas\":{\"maximo\":6,\"minimo\":1},\"bandeira\":[],\"rede\":null}]}";

    private static FikonCondicao condicao(int indice) {
        JsonObject json = new Gson().fromJson(RETORNO, JsonObject.class);
        return new Gson().fromJson(json.getAsJsonArray("condicoes").get(indice), FikonCondicao.class);
    }

    @Test
    public void rotuloNoSelectENomeDoTipoMenosChave() {
        assertEquals("Dinheiro - 280001", condicao(0).rotulo());
        assertEquals("Boleto - 280003", condicao(1).rotulo());
        assertEquals("Boleto - 280003", FikonCondPagamento.de(condicao(1)).toString());
        assertEquals("280003", FikonCondPagamento.de(condicao(1)).getCondpgto());
    }

    @Test
    public void codigoDoTipoDeDocumentoVemDaApi() {
        assertEquals("DH", condicao(0).codigoTipoDocumento());
        assertEquals("BO", condicao(1).codigoTipoDocumento());
    }

    @Test
    public void boletoRespeitaMinimoMaximoEParcelaMinima() {
        FikonCondicao boleto = condicao(1); // 1 a 6x, parcela mínima R$ 80

        // Total alto: vale de 1 a 6.
        assertEquals(6, boleto.parcelasMaximoParaTotal(1000));
        assertNull(boleto.validarParcelas(6, 1000));
        assertNotNull(boleto.validarParcelas(7, 1000));
        assertNotNull(boleto.validarParcelas(0, 1000));

        // R$ 300: no máximo 3x (3 x R$ 100 >= R$ 80; 4 x R$ 75 < R$ 80).
        assertEquals(3, boleto.parcelasMaximoParaTotal(300));
        assertNull(boleto.validarParcelas(3, 300));
        assertNotNull(boleto.validarParcelas(4, 300));

        // R$ 480: exatamente 6 x R$ 80.
        assertNull(boleto.validarParcelas(6, 480));

        // R$ 50: nem 1 parcela atinge o mínimo.
        assertNotNull(boleto.validarParcelas(1, 50));

        assertEquals("De 1 a 3x · parcela mínima R$ 80,00", boleto.dicaParcelas(300));
    }

    @Test
    public void dinheiroSoAVista() {
        FikonCondicao dinheiro = condicao(0);
        assertNull(dinheiro.validarParcelas(1, 754.80));
        assertNotNull(dinheiro.validarParcelas(2, 754.80));
    }
}
