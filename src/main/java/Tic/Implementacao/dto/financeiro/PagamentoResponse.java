package Tic.Implementacao.dto.financeiro;

import Tic.Implementacao.model.MetodoPagamento;
import Tic.Implementacao.model.Pagamento;
import Tic.Implementacao.model.StatusPagamento;
import Tic.Implementacao.model.TipoCobranca;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Pagamento sem Fatura, Aluno, Academia e Usuario aninhados.
 * Mantém os dados do Pix para o dono da fatura pagar; omite rastros internos do provedor.
 */
public record PagamentoResponse(Long id, Long faturaId, Long inscricaoGraduacaoId, TipoCobranca tipoCobranca,
                                BigDecimal valor, MetodoPagamento metodo, StatusPagamento status, String provedor,
                                String pixCopiaCola, String pixQrCodeUrl, String pixQrCodeBase64,
                                LocalDateTime dataExpiracao, LocalDateTime pagoEm, LocalDateTime criadoEm,
                                LocalDateTime conciliadoEm, String observacao) {

    public static PagamentoResponse from(Pagamento pagamento) {
        return new PagamentoResponse(
                pagamento.getId(),
                pagamento.getFatura() == null ? null : pagamento.getFatura().getId(),
                pagamento.getInscricaoGraduacao() == null ? null : pagamento.getInscricaoGraduacao().getId(),
                pagamento.getTipoCobranca(),
                pagamento.getValor(),
                pagamento.getMetodo(),
                pagamento.getStatus(),
                pagamento.getProvedor(),
                pagamento.getPixCopiaCola(),
                pagamento.getPixQrCodeUrl(),
                pagamento.getPixQrCodeBase64(),
                pagamento.getDataExpiracao(),
                pagamento.getPagoEm(),
                pagamento.getCriadoEm(),
                pagamento.getConciliadoEm(),
                pagamento.getObservacao());
    }
}
