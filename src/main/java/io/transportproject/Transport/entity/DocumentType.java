package io.transportproject.Transport.entity;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

public enum DocumentType {
    RG,
    COMPROVANTE_RESIDENCIA,
    DECLARACAO_DA_INSTITUICAO,
    OUTROS;

    public static Set<DocumentType> requiredTypes() {
        return EnumSet.of(RG, COMPROVANTE_RESIDENCIA, DECLARACAO_DA_INSTITUICAO);
    }

    public static DocumentType fromValue(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de documento inválido");
        }

        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "RG", "RG OU CPF" -> RG;
            case "COMPROVANTE_RESIDENCIA", "COMPROVANTE DE RESIDÊNCIA", "COMPROVANTE DE RESIDENCIA" -> COMPROVANTE_RESIDENCIA;
            case "DECLARACAO_DA_INSTITUICAO", "DECLARAÇÃO DE VÍNCULO", "DECLARACAO DE VINCULO" -> DECLARACAO_DA_INSTITUICAO;
            case "OUTROS" -> OUTROS;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de documento inválido");
        };
    }
}
