package br.com.acalfortaleza.fikonmais.models.fikon;

import com.google.gson.annotations.SerializedName;

import java.text.Normalizer;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/**
 * Condição de pagamento de GET pedidos/pesquisarCondicoes. Exemplo real:
 * { "codigo": "Boleto 1X a 6X", "chave": 280003, "nome": null,
 *   "tipoDeDocumento": [{ "chave": "-1898188229", "codigo": "BO", "nome": "Boleto" }],
 *   "valorMinimoDaParcela": 80, "numParcelas": { "maximo": 6, "minimo": 1 } }
 */
public class FikonCondicao {
    @SerializedName("chave")
    public long chave;

    /** Descrição da condição (ex.: "Boleto 1X a 6X"); "nome" costuma vir null. */
    @SerializedName("codigo")
    public String codigo;

    @SerializedName("nome")
    public String nome;

    @SerializedName("tipoDeDocumento")
    public List<Ref> tipoDeDocumento;

    @SerializedName("numParcelas")
    public Parcelas numParcelas;

    @SerializedName("bandeira")
    public List<Ref> bandeira;

    @SerializedName("rede")
    public String rede;

    @SerializedName("tipoParcelamento")
    public String tipoParcelamento;

    @SerializedName("valorMinimoDaParcela")
    public double valorMinimoDaParcela;

    public static class Ref {
        /** Vem como texto no tipo de documento (ex.: "-1898188229"). */
        @SerializedName("chave")
        public String chave;

        /** Código do tipo de documento (DH, BO, CC, CD, PIX...). */
        @SerializedName("codigo")
        public String codigo;

        @SerializedName("nome")
        public String nome;
    }

    public static class Parcelas {
        @SerializedName("minimo")
        public int minimo;

        @SerializedName("maximo")
        public int maximo;
    }

    private Ref tipo() {
        return tipoDeDocumento == null || tipoDeDocumento.isEmpty() ? null : tipoDeDocumento.get(0);
    }

    public String nomeTipoDocumento() {
        Ref tipo = tipo();
        return tipo == null ? null : tipo.nome;
    }

    /**
     * Rótulo da condição na lista: "nome do tipo de documento - chave" (ex.: "Boleto - 280003").
     * Sem tipo de documento, usa a descrição da condição.
     */
    public String rotulo() {
        String base = vazio(nomeTipoDocumento()) ? (vazio(nome) ? codigo : nome) : nomeTipoDocumento();
        return (vazio(base) ? "Condição" : base.trim()) + " - " + chave;
    }

    /**
     * Código do tipo de documento que "pagamentos[].tipo" espera (CC, CD, PIX, BO, DH).
     * Usa o código que a rota devolve; sem ele, deduz pelo nome.
     */
    public String codigoTipoDocumento() {
        Ref tipo = tipo();
        if (tipo != null && !vazio(tipo.codigo)) {
            return tipo.codigo.trim();
        }
        String texto = normalizar(tipo != null && tipo.nome != null ? tipo.nome
                : (nome != null ? nome : codigo));
        if (texto.contains("PIX")) {
            return "PIX";
        }
        if (texto.contains("DEBITO")) {
            return "CD";
        }
        if (texto.contains("CREDITO") || texto.contains("CARTAO")) {
            return "CC";
        }
        if (texto.contains("BOLETO")) {
            return "BO";
        }
        if (texto.contains("DINHEIRO") || texto.contains("ESPECIE")) {
            return "DH";
        }
        return null;
    }

    // ---------- Regra de parcelas ----------

    public int parcelasMinimo() {
        return numParcelas == null || numParcelas.minimo < 1 ? 1 : numParcelas.minimo;
    }

    public int parcelasMaximo() {
        int max = numParcelas == null ? 1 : numParcelas.maximo;
        return Math.max(parcelasMinimo(), max);
    }

    /**
     * Maior quantidade de parcelas para o total, respeitando o máximo da condição e o valor
     * mínimo da parcela. Ex.: máx. 6, mín. R$ 80, total R$ 300 -> 3 parcelas.
     * Pode ficar abaixo do mínimo de parcelas quando o total não comporta a condição.
     */
    public int parcelasMaximoParaTotal(double total) {
        int max = parcelasMaximo();
        if (valorMinimoDaParcela <= 0 || total <= 0) {
            return max;
        }
        int porValor = (int) Math.floor(total / valorMinimoDaParcela + 1e-9);
        return Math.min(max, porValor);
    }

    /** Mensagem de erro para a quantidade informada, ou null se ela vale para o total. */
    public String validarParcelas(int quantidade, double total) {
        int min = parcelasMinimo();
        int maxTotal = parcelasMaximoParaTotal(total);
        if (maxTotal < min) {
            return "Total abaixo do mínimo desta condição ("
                    + min + "x de " + moeda(valorMinimoDaParcela) + ")";
        }
        if (quantidade < min) {
            return "Mínimo de " + min + (min == 1 ? " parcela" : " parcelas") + " nesta condição";
        }
        if (quantidade > parcelasMaximo()) {
            return "Máximo de " + parcelasMaximo() + " parcelas nesta condição";
        }
        if (quantidade > maxTotal) {
            return "Parcela mínima de " + moeda(valorMinimoDaParcela)
                    + ": para este total, no máximo " + maxTotal + "x";
        }
        return null;
    }

    /** Texto de ajuda sob o campo: faixa permitida para o total atual. */
    public String dicaParcelas(double total) {
        int min = parcelasMinimo();
        int maxTotal = Math.max(min, parcelasMaximoParaTotal(total));
        String faixa = min == maxTotal ? (min + "x") : ("De " + min + " a " + maxTotal + "x");
        return valorMinimoDaParcela > 0
                ? faixa + " · parcela mínima " + moeda(valorMinimoDaParcela)
                : faixa;
    }

    private static String moeda(double valor) {
        return NumberFormat.getCurrencyInstance(new Locale("pt", "BR")).format(valor);
    }

    private static boolean vazio(String valor) {
        return valor == null || valor.trim().isEmpty() || "null".equalsIgnoreCase(valor.trim());
    }

    private static String normalizar(String valor) {
        if (valor == null) {
            return "";
        }
        return Normalizer.normalize(valor, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return rotulo();
    }
}
