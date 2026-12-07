package Tic.Implementacao.service;

import Tic.Implementacao.exception.NegocioException;
import Tic.Implementacao.model.EventoGraduacao;
import Tic.Implementacao.model.StatusEventoGraduacao;
import Tic.Implementacao.security.PermissaoService;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Ponto único das transições de status de eventos de graduação (revisão A1).
 *
 * Nenhum outro caminho (criação, PUT) altera o status. Cada destino tem a sua permissão:
 * cancelar é alteração contratual (só ADMIN); publicar e concluir são operacionais (equipe).
 * As origens permitidas reproduzem as regras que já existiam em publicar, cancelar e concluir.
 */
public final class TransicaoStatusEventoGraduacao {

    private static final Set<StatusEventoGraduacao> FINAIS =
            EnumSet.of(StatusEventoGraduacao.CANCELADO, StatusEventoGraduacao.CONCLUIDO);

    private static final Map<StatusEventoGraduacao, Set<StatusEventoGraduacao>> ORIGENS = Map.of(
            StatusEventoGraduacao.PUBLICADO, EnumSet.complementOf(EnumSet.copyOf(FINAIS)),
            StatusEventoGraduacao.CANCELADO, EnumSet.complementOf(EnumSet.of(StatusEventoGraduacao.CONCLUIDO)),
            StatusEventoGraduacao.CONCLUIDO, EnumSet.complementOf(EnumSet.copyOf(FINAIS))
    );

    private TransicaoStatusEventoGraduacao() {
    }

    public static void aplicar(PermissaoService permissaoService, EventoGraduacao evento,
                               StatusEventoGraduacao destino, LocalDateTime agora) {
        if (destino == StatusEventoGraduacao.CANCELADO) {
            permissaoService.exigirGestaoContratual();
        } else {
            permissaoService.exigirAdminOuProfessor();
        }
        Set<StatusEventoGraduacao> origens = ORIGENS.get(destino);
        if (origens == null || !origens.contains(evento.getStatus())) {
            throw new NegocioException("Transição de status não permitida: " + evento.getStatus() + " → " + destino);
        }
        evento.setStatus(destino);
        evento.setAtualizadoEm(agora);
    }
}
