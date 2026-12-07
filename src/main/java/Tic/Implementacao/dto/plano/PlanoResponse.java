package Tic.Implementacao.dto.plano;

import Tic.Implementacao.model.Plano;
import Tic.Implementacao.model.TipoPlano;

import java.math.BigDecimal;

/** Plano sem a entidade Academia aninhada. */
public record PlanoResponse(Long id, TipoPlano tipo, Integer quantidadeAulasSemana, BigDecimal valor, Boolean ativo,
                            Integer diaVencimentoPadrao) {

    public static PlanoResponse from(Plano plano) {
        return from(plano, true);
    }

    /** A4: sem acesso financeiro, o vencimento padrão fica oculto (revelaria o vencimento dos alunos). */
    public static PlanoResponse from(Plano plano, boolean incluirFinanceiro) {
        if (plano == null) {
            return null;
        }
        return new PlanoResponse(plano.getId(), plano.getTipo(), plano.getQuantidadeAulasSemana(),
                plano.getValor(), plano.getAtivo(), incluirFinanceiro ? plano.getDiaVencimentoPadrao() : null);
    }
}
