package Tic.Implementacao.dto.financeiro;

import Tic.Implementacao.model.Fatura;
import Tic.Implementacao.model.StatusFatura;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Fatura sem as entidades Aluno e Academia aninhadas. */
public record FaturaResponse(Long id, Long alunoId, String alunoNome, LocalDate mesReferencia,
                             LocalDate dataVencimento, BigDecimal valor, StatusFatura status,
                             LocalDateTime criadoEm, LocalDateTime atualizadoEm) {

    public static FaturaResponse from(Fatura fatura) {
        return new FaturaResponse(
                fatura.getId(),
                fatura.getAluno() == null ? null : fatura.getAluno().getId(),
                fatura.getAluno() == null ? null : fatura.getAluno().getNome(),
                fatura.getMesReferencia(),
                fatura.getDataVencimento(),
                fatura.getValor(),
                fatura.getStatus(),
                fatura.getCriadoEm(),
                fatura.getAtualizadoEm());
    }
}
