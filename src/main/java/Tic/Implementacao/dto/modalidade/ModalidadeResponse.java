package Tic.Implementacao.dto.modalidade;

import Tic.Implementacao.model.Modalidade;
import Tic.Implementacao.model.TipoModalidade;

/** Modalidade sem a entidade Academia aninhada. */
public record ModalidadeResponse(Long id, String nome, String descricao, boolean ativa,
                                 TipoModalidade tipoModalidade, Double valorMensalidade) {

    public static ModalidadeResponse from(Modalidade modalidade) {
        return new ModalidadeResponse(modalidade.getId(), modalidade.getNome(), modalidade.getDescricao(),
                modalidade.isAtiva(), modalidade.getTipoModalidade(), modalidade.getValorMensalidade());
    }
}
