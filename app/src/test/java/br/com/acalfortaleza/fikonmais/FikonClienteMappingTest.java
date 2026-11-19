package br.com.acalfortaleza.fikonmais;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import com.google.gson.Gson;

import org.junit.Test;

import java.lang.reflect.Method;

import br.com.acalfortaleza.fikonmais.helper.FikonApiClient;
import br.com.acalfortaleza.fikonmais.models.Cliente;
import br.com.acalfortaleza.fikonmais.models.Enderecos;
import br.com.acalfortaleza.fikonmais.models.fikon.FikonCliente;
import br.com.acalfortaleza.fikonmais.models.fikon.FikonClienteResponse;

/** Confere a conversão do retorno de GET cliente (exemplo real da Fikon) para o formulário. */
public class FikonClienteMappingTest {

    private static final String RETORNO = "{\"sucesso\":true,\"dados\":[{"
            + "\"codigo\":\"C100004\",\"classe\":\"Pessoa Fisica\",\"emailBoleto\":\"\","
            + "\"enderecosAdicionais\":[{\"entrega\":true,\"classe\":\"Principal\",\"bairro\":\"Itaperi\","
            + "\"chave\":679819,\"numero\":\"1671\",\"uf\":\"CE\",\"cobranca\":true,\"logradouro\":\"BETEL\","
            + "\"complemento\":\"BL. C AP. 107\",\"cidade\":\"Fortaleza\",\"tipoLogradouro\":\"Rua\",\"cep\":\"60741810\"}],"
            + "\"celular\":\"\",\"email\":\"\",\"razaoSocial\":\"\",\"observacao\":\"\",\"homepage\":\"\","
            + "\"fone\":\"085 4932016\",\"matrizGrupo\":\"\","
            + "\"fiscal\":{\"inscMunicipal\":\"\",\"compFiscal\":\"Não Contribuinte\",\"tipoEnteGov\":\"\","
            + "\"validadeSuframa\":null,\"suframa\":\"\",\"inscEstadual\":\"\",\"caracteristica\":\"\",\"obsSuframa\":\"\"},"
            + "\"zonaRepresentante\":\"\",\"chave\":679818,\"nome\":\"JOAO TELES NOGUEIRA\",\"vendedor\":\"\","
            + "\"enderecoPrincipal\":{\"pontoRefer\":\"\",\"bairro\":\"Itaperi\",\"numero\":\"1671\",\"uf\":\"CE\","
            + "\"logradouro\":\"BETEL\",\"complemento\":\"BL. C AP. 107\",\"cidade\":\"Fortaleza\",\"pais\":\"\","
            + "\"zona\":\"\",\"cep\":\"60741810\",\"tipoLogradouro\":\"Rua\"},"
            + "\"pessoal\":{\"emissaoRg\":null,\"nacionalidade\":\"\",\"naturalidade\":\"\",\"cartProfissional\":\"\","
            + "\"passaporte\":\"\",\"rg\":\"\",\"nomeMae\":\"\",\"sexo\":\"\",\"nascimento\":null,\"estadoCivil\":\"\","
            + "\"emissorRg\":\"\",\"cnh\":\"\",\"emissaoCartProfis\":null,\"nomePai\":\"\",\"categHabilit\":\"\"},"
            + "\"segmento\":\"\",\"cpfcnpj\":\"218.309.752-34\",\"emailAlternativo\":\"\"}]}";

    private static Cliente mapear(String json) throws Exception {
        FikonClienteResponse response = new Gson().fromJson(json, FikonClienteResponse.class);
        Method map = FikonApiClient.class.getDeclaredMethod("mapCliente", FikonCliente.class);
        map.setAccessible(true);
        return (Cliente) map.invoke(null, response.getDados().get(0));
    }

    @Test
    public void mapeiaClienteDaFikonParaOFormulario() throws Exception {
        Cliente cliente = mapear(RETORNO);

        assertEquals("21830975234", cliente.getCgccpf());
        assertEquals("JOAO TELES NOGUEIRA", cliente.getNomcli());
        assertEquals("F", cliente.getNatjur());
        assertEquals(679818, cliente.getCodcli());
        assertEquals("C100004", cliente.getFikonMetadata().getCodigo());
        assertEquals("CADASTRADO", cliente.getTipo());

        // Telefone "085 4932016": 0 de longa distância, DDD 85, número de 7 dígitos.
        assertEquals("85", cliente.getDddFone1());
        assertEquals("4932016", cliente.getFone1());

        // Nada que a tela compara com equals() pode vir null.
        assertEquals("", cliente.getDtnasc());
        assertEquals("", cliente.getSexo());
        assertEquals("", cliente.getCelular());
        assertEquals("", cliente.getFone2());
        assertEquals("", cliente.getConsultor());
        assertEquals("", cliente.getEmail());
        assertEquals("", cliente.getObs());
        assertEquals("", cliente.getSitcred());

        // O endereço principal se repete em enderecosAdicionais: aparece uma vez só.
        assertNotNull(cliente.getEnderecos());
        assertEquals(1, cliente.getEnderecos().size());
        Enderecos endereco = cliente.getEnderecos().get(0);
        assertEquals("60741810", endereco.getCep());
        assertEquals("Rua", endereco.getCodlograd());
        assertEquals("BETEL", endereco.getEnder());
        assertEquals("1671", endereco.getNumero());
        assertEquals("Itaperi", endereco.getBairro());
        assertEquals("Fortaleza", endereco.getCidade());
        assertEquals("CE", endereco.getUf());
        assertEquals("BL. C AP. 107", endereco.getComplemento());
        assertEquals("", endereco.getReferencia());
        assertEquals("R", endereco.getTpender());
    }

    /**
     * A lista de clientes e o cadastro chamam equals()/substring()/format() direto nos campos
     * (ex.: getDtAtuCad().equals(""), real.format(getSaldo())). Qualquer texto ou número null
     * derruba a tela ("tela branca" e volta ao menu). Confere todos de uma vez.
     */
    @Test
    public void nenhumCampoDeTextoOuValorFicaNull() throws Exception {
        Cliente cliente = mapear(RETORNO);
        StringBuilder nulos = new StringBuilder();
        for (Method getter : Cliente.class.getMethods()) {
            Class<?> tipo = getter.getReturnType();
            boolean texto = tipo == String.class;
            boolean numero = tipo == Double.class || tipo == Integer.class;
            if (getter.getParameterTypes().length != 0
                    || !(getter.getName().startsWith("get")) || !(texto || numero)) {
                continue;
            }
            if (getter.invoke(cliente) == null) {
                nulos.append(getter.getName()).append(' ');
            }
        }
        assertEquals("Campos null: " + nulos, "", nulos.toString().trim());

        for (Enderecos endereco : cliente.getEnderecos()) {
            for (Method getter : Enderecos.class.getMethods()) {
                if (getter.getParameterTypes().length == 0 && getter.getName().startsWith("get")
                        && getter.getReturnType() == String.class
                        && getter.getName().matches("get(Cep|Codlograd|Ender|Numero|Bairro|Cidade|Uf|Complemento|Tpender|Referencia)")) {
                    assertNotNull(getter.getName(), getter.invoke(endereco));
                }
            }
            org.junit.Assert.assertTrue("Codend > 0", endereco.getCodend() > 0);
        }
        assertEquals(1, cliente.getQtdendereco());
    }

    @Test
    public void separaTelefones() throws Exception {
        Method split = FikonApiClient.class.getDeclaredMethod("splitPhone", String.class);
        split.setAccessible(true);
        assertArrayEq(new String[]{"85", "4932016"}, (String[]) split.invoke(null, "085 4932016"));
        assertArrayEq(new String[]{"62", "977770000"}, (String[]) split.invoke(null, "(62) 97777-0000"));
        assertArrayEq(new String[]{"62", "977770000"}, (String[]) split.invoke(null, "62977770000"));
        assertArrayEq(new String[]{"62", "977770000"}, (String[]) split.invoke(null, "+55 62 97777-0000"));
        assertArrayEq(new String[]{"", ""}, (String[]) split.invoke(null, ""));
    }

    @Test
    public void pessoaJuridicaEDataDeNascimento() throws Exception {
        String pj = RETORNO.replace("\"Pessoa Fisica\"", "\"Pessoa Juridica\"")
                .replace("\"razaoSocial\":\"\"", "\"razaoSocial\":\"LOJA EXEMPLO\"")
                .replace("\"inscEstadual\":\"\"", "\"inscEstadual\":\"061234567\"");
        Cliente cliente = mapear(pj);
        assertEquals("J", cliente.getNatjur());
        assertEquals("LOJA EXEMPLO", cliente.getFantasia());
        assertEquals("061234567", cliente.getInscr());
        assertEquals("C", cliente.getEnderecos().get(0).getTpender());

        String pf = RETORNO.replace("\"nascimento\":null", "\"nascimento\":\"1985-04-12\"")
                .replace("\"sexo\":\"\"", "\"sexo\":\"M\"");
        Cliente pessoa = mapear(pf);
        assertEquals("12/04/1985", pessoa.getDtnasc());
        assertEquals("M", pessoa.getSexo());
    }

    private static void assertArrayEq(String[] esperado, String[] atual) {
        assertEquals(esperado[0], atual[0]);
        assertEquals(esperado[1], atual[1]);
    }
}
