package br.com.nathan.ecommerce_tech_java.models;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

// @Component permite ao Spring injetar a chave a partir do .env / application.properties
@Component
@Converter
public class CpfConverter implements AttributeConverter<String, String> {

    private static final String ALGORITMO = "AES";

    private final SecretKeySpec chave;

    public CpfConverter(@Value("${app.crypto.cpf-key}") String chaveSecreta) {
        byte[] bytes = chaveSecreta.getBytes(StandardCharsets.UTF_8);
        if (bytes.length != 16 && bytes.length != 24 && bytes.length != 32) {
            throw new IllegalStateException(
                    "CPF_ENCRYPTION_KEY deve ter exatamente 16, 24 ou 32 caracteres (atual: " + bytes.length + ")");
        }
        this.chave = new SecretKeySpec(bytes, ALGORITMO);
    }

    @Override
    public String convertToDatabaseColumn(String cpfReal) {
        if (cpfReal == null) return null;
        try {
            Cipher cipher = Cipher.getInstance(ALGORITMO);
            cipher.init(Cipher.ENCRYPT_MODE, chave);
            return Base64.getEncoder().encodeToString(cipher.doFinal(cpfReal.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new RuntimeException("Erro ao criptografar o CPF", e);
        }
    }

    @Override
    public String convertToEntityAttribute(String cpfCriptografado) {
        if (cpfCriptografado == null) return null;
        try {
            Cipher cipher = Cipher.getInstance(ALGORITMO);
            cipher.init(Cipher.DECRYPT_MODE, chave);
            return new String(cipher.doFinal(Base64.getDecoder().decode(cpfCriptografado)), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Erro ao descriptografar o CPF", e);
        }
    }
}