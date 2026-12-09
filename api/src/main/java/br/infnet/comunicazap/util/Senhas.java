package br.infnet.comunicazap.util;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hash de senha com PBKDF2 (a senha em texto puro nunca é gravada). */
public final class Senhas {

    private static final int ITERACOES = 65_536;
    private static final SecureRandom RANDOM = new SecureRandom();

    private Senhas() {
    }

    public static String gerarHash(String senha) {
        byte[] sal = new byte[16];
        RANDOM.nextBytes(sal);
        byte[] hash = pbkdf2(senha, sal, ITERACOES);
        return "pbkdf2$" + ITERACOES + "$" + Base64.getEncoder().encodeToString(sal) + "$"
                + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean confere(String senha, String senhaHash) {
        if (senha == null || senhaHash == null) return false;
        String[] p = senhaHash.split("\\$");
        if (p.length != 4) return false;
        byte[] sal = Base64.getDecoder().decode(p[2]);
        byte[] esperado = Base64.getDecoder().decode(p[3]);
        byte[] calculado = pbkdf2(senha, sal, Integer.parseInt(p[1]));
        return MessageDigest.isEqual(esperado, calculado);
    }

    private static byte[] pbkdf2(String senha, byte[] sal, int iteracoes) {
        try {
            PBEKeySpec spec = new PBEKeySpec(senha.toCharArray(), sal, iteracoes, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar hash de senha", e);
        }
    }
}
