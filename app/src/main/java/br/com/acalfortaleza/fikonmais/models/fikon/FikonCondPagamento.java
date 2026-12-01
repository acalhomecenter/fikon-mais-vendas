package br.com.acalfortaleza.fikonmais.models.fikon;

import br.com.acalfortaleza.fikonmais.models.CondPagamento;

/**
 * Condição da Fikon no modelo das telas (Condpgto = chave da condição, Descricao = nome do
 * tipo de documento). Os selects montam a lista com toString(): aqui sai "Boleto - 280003".
 */
public class FikonCondPagamento extends CondPagamento {
    private String rotulo;

    public static FikonCondPagamento de(FikonCondicao condicao) {
        FikonCondPagamento cond = new FikonCondPagamento();
        cond.setCondpgto(String.valueOf(condicao.chave));
        String tipo = condicao.nomeTipoDocumento();
        cond.setDescricao(tipo != null && !tipo.trim().isEmpty() ? tipo.trim() : condicao.codigo);
        cond.setTemEntrada("N");
        cond.rotulo = condicao.rotulo();
        return cond;
    }

    public String getRotulo() {
        return rotulo;
    }

    @Override
    public String toString() {
        return rotulo != null ? rotulo : super.toString();
    }
}
