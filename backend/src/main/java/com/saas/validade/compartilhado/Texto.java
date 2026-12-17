package com.saas.validade.compartilhado;

/**
 * Regras de texto vindo do usuário (colado de WhatsApp, planilha, site).
 * Atenção: String.trim() e String.strip() NÃO removem o espaço não quebrável U+00A0,
 * porque Character.isWhitespace o exclui de propósito. Por isso existe este utilitário.
 */
public final class Texto {

    private Texto() {
    }

    /** Espaços Unicode (inclui U+00A0) e caracteres de formato invisíveis (inclui U+200B e U+FEFF). */
    public static boolean invisivel(int c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c) || Character.getType(c) == Character.FORMAT;
    }

    /** Remove caracteres invisíveis das pontas. null continua null. */
    public static String aparar(String texto) {
        if (texto == null) {
            return null;
        }
        int inicio = 0;
        int fim = texto.length();
        while (inicio < fim && invisivel(texto.codePointAt(inicio))) {
            inicio += Character.charCount(texto.codePointAt(inicio));
        }
        while (fim > inicio && invisivel(texto.codePointBefore(fim))) {
            fim -= Character.charCount(texto.codePointBefore(fim));
        }
        return texto.substring(inicio, fim);
    }
}
