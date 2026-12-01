package br.com.acalfortaleza.fikonmais.helper;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.View;
import android.widget.TextView;

/** Utilidades de apresentação do redesign (formatação segura e selos de status). */
public final class UiFormat {

    private UiFormat() {
    }

    /**
     * "Cpf: 123.456.789-09" / "Cnpj: 12.345.678/0001-90". Documento vazio ou com tamanho
     * inesperado volta sem máscara (ou vazio), sem quebrar a tela.
     */
    public static String documento(String cgccpf) {
        String d = cgccpf == null ? "" : cgccpf.replaceAll("[^0-9]", "");
        if (d.length() == 11) {
            return "Cpf: " + d.substring(0, 3) + "." + d.substring(3, 6) + "."
                    + d.substring(6, 9) + "-" + d.substring(9, 11);
        }
        if (d.length() == 14) {
            return "Cnpj: " + d.substring(0, 2) + "." + d.substring(2, 5) + "."
                    + d.substring(5, 8) + "/" + d.substring(8, 12) + "-" + d.substring(12, 14);
        }
        return d.isEmpty() ? "" : d;
    }

    /** Selo de status: texto com cor e fundo suave da mesma cor. Rótulo vazio esconde o selo. */
    public static void status(TextView chip, String rotulo, String corHex) {
        if (chip == null) {
            return;
        }
        if (rotulo == null || rotulo.trim().isEmpty()) {
            chip.setVisibility(View.GONE);
            return;
        }
        int cor = Color.parseColor(corHex);
        chip.setText(rotulo);
        chip.setTextColor(cor);
        chip.setBackgroundTintList(ColorStateList.valueOf(
                Color.argb(36, Color.red(cor), Color.green(cor), Color.blue(cor))));
        chip.setVisibility(View.VISIBLE);
    }

    public static boolean igual(String valor, String esperado) {
        return valor != null && valor.equals(esperado);
    }
}
