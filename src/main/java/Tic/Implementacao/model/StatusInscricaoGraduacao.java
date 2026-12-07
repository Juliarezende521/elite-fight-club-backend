package Tic.Implementacao.model;

public enum StatusInscricaoGraduacao {
    PENDENTE_PAGAMENTO,
    PAGAMENTO_PROCESSANDO,
    PAGA,
    CONFIRMADA,
    CANCELADA,
    EXPIRADA,
    AUSENTE,
    EM_AVALIACAO,
    APROVADA,
    REPROVADA,
    CONCLUIDA,

    /** Somente apresentação (N13): inscrição ativa vista por quem não tem acesso financeiro. Nunca persistido. */
    INSCRITO,
    /** Somente apresentação (N13): inscrição cancelada ou expirada, sem revelar o motivo. Nunca persistido. */
    ENCERRADA;

    /**
     * N13: visão operacional para quem não tem acesso financeiro. Os status anteriores ao evento dependem de
     * pagamento (pendente, processando, paga, confirmada; expirada = não pagou no prazo), então são agrupados.
     * Os status do dia do evento em diante (presença, avaliação, resultado) são pedagógicos e continuam visíveis.
     */
    public StatusInscricaoGraduacao visaoOperacional() {
        return switch (this) {
            case PENDENTE_PAGAMENTO, PAGAMENTO_PROCESSANDO, PAGA, CONFIRMADA -> INSCRITO;
            case CANCELADA, EXPIRADA -> ENCERRADA;
            default -> this;
        };
    }

    /** true para status cujo filtro revelaria situação financeira (N13). */
    public boolean revelaSituacaoFinanceira() {
        return visaoOperacional() != this || this == INSCRITO || this == ENCERRADA;
    }
}
